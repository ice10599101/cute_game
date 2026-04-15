import asyncio
import json
import os
from datetime import datetime, timedelta
from decimal import Decimal, ROUND_HALF_UP
from typing import Optional

import akshare as ak
import pandas as pd
from loguru import logger
from sqlalchemy import delete

from app.database import async_session
from app.models import (
    DailyStock, LimitUpRecord, LimitDownRecord, BrokenBoardRecord,
    SectorIndex, SectorFundFlow, IndexDaily, DragonTigerRecord,
    MarginTrading, StrongStockPool, BlockTrade,
)

os.environ.pop("http_proxy", None)
os.environ.pop("https_proxy", None)
os.environ.pop("HTTP_PROXY", None)
os.environ.pop("HTTPS_PROXY", None)
os.environ["NO_PROXY"] = "*"

INDEX_CODES = {
    "000001": "上证指数",
    "399001": "深证成指",
    "399006": "创业板指",
}


class DataDownloader:
    """数据下载器 — 基于 AKShare"""

    MAX_RETRIES = 2
    RETRY_DELAY = 2

    async def download_daily_stock(self, date: str, overwrite: bool = False) -> dict:
        logger.info(f"开始下载 {date} 全部股票数据（AKShare）")
        result = {"date": date, "status": "running", "records": 0, "errors": []}

        async with async_session() as session:
            try:
                ak_date = date.replace("-", "")

                spot_df = await self._get_with_retry(lambda: ak.stock_zh_a_spot_em(), "全市场行情(东方财富)")
                if isinstance(spot_df, Exception) or spot_df is None or spot_df.empty:
                    logger.warning("东方财富行情接口不可用，切换至新浪数据源...")
                    spot_df = await self._get_with_retry(lambda: ak.stock_zh_a_spot(), "全市场行情(新浪)")
                    if not (isinstance(spot_df, Exception) or spot_df is None or spot_df.empty):
                        spot_df = self._convert_sina_spot_to_em(spot_df)

                await asyncio.sleep(1)

                zt_df = await self._get_with_retry(lambda: ak.stock_zt_pool_em(date=ak_date), f"涨停池({ak_date})")
                await asyncio.sleep(0.5)

                dt_df = await self._get_with_retry(lambda: ak.stock_zt_pool_dtgc_em(date=ak_date), f"跌停池({ak_date})")
                await asyncio.sleep(0.5)

                zb_df = await self._get_with_retry(lambda: ak.stock_zt_pool_zbgc_em(date=ak_date), f"炸板池({ak_date})")
                await asyncio.sleep(1)

                ind_board_df = await self._get_with_retry(lambda: ak.stock_board_industry_name_em(), "行业板块(东方财富)")
                if isinstance(ind_board_df, Exception) or ind_board_df is None:
                    logger.warning("东方财富行业板块接口不可用，切换至同花顺...")
                    ind_board_df = await self._get_with_retry(lambda: ak.stock_board_industry_summary_ths(), "行业板块(同花顺)")
                    if not (isinstance(ind_board_df, Exception) or ind_board_df is None):
                        ind_board_df = self._convert_ths_industry_board(ind_board_df)
                await asyncio.sleep(1)

                con_board_df = await self._get_with_retry(lambda: ak.stock_board_concept_name_em(), "概念板块(东方财富)")
                if isinstance(con_board_df, Exception) or con_board_df is None:
                    logger.warning("东方财富概念板块接口不可用，从资金流向数据提取...")
                    con_board_df = None
                await asyncio.sleep(1)

                ind_fund_df = await self._get_with_retry(lambda: ak.stock_fund_flow_industry(), "行业资金流向")
                await asyncio.sleep(0.5)

                con_fund_df = await self._get_with_retry(lambda: ak.stock_fund_flow_concept(), "概念资金流向")
                await asyncio.sleep(0.5)

                lhb_df = await self._get_with_retry(
                    lambda: ak.stock_lhb_detail_em(start_date=ak_date, end_date=ak_date), "龙虎榜"
                )
                await asyncio.sleep(0.5)

                strong_df = await self._get_with_retry(lambda: ak.stock_zt_pool_strong_em(date=ak_date), "强势股池")
                await asyncio.sleep(0.5)

                # 大宗交易：统计接口 + 明细接口
                block_df = await self._get_with_retry(lambda: ak.stock_dzjy_sctj(), "大宗交易统计")
                await asyncio.sleep(0.5)
                block_detail_df = await self._get_with_retry(lambda: ak.stock_dzjy_mrmx(start_date=ak_date, end_date=ak_date), "大宗交易明细")
                await asyncio.sleep(0.5)

                # 融资融券：个股明细接口不可用，改用沪市汇总
                margin_df = await self._get_with_retry(
                    lambda: ak.stock_margin_sse(start_date=ak_date, end_date=ak_date), "融资融券(沪市汇总)"
                )

                if isinstance(spot_df, Exception) or spot_df is None or spot_df.empty:
                    error_msg = f"全市场行情获取失败: {spot_df if isinstance(spot_df, Exception) else '空数据'}"
                    logger.error(error_msg)
                    result["errors"].append(error_msg)
                    day_info = {}
                else:
                    day_info = self._parse_spot_data(spot_df)

                zt_info = self._parse_limit_up(zt_df) if not isinstance(zt_df, Exception) and zt_df is not None else {}
                dt_info = self._parse_limit_down(dt_df) if not isinstance(dt_df, Exception) and dt_df is not None else {}
                zb_info = self._parse_broken_board(zb_df) if not isinstance(zb_df, Exception) and zb_df is not None else {}

                self._backfill_industry(day_info, zt_info, dt_info)

                logger.info(
                    f"数据解析完成: 行情{len(day_info)}只, 涨停{len(zt_info)}只, "
                    f"跌停{len(dt_info)}只, 炸板{len(zb_info)}只"
                )

                for table in [DailyStock, LimitUpRecord, LimitDownRecord, BrokenBoardRecord,
                              SectorIndex, SectorFundFlow, IndexDaily, DragonTigerRecord,
                              MarginTrading, StrongStockPool, BlockTrade]:
                    if hasattr(table, 'trade_date'):
                        await session.execute(delete(table).where(table.trade_date == date))

                self._save_limit_records(session, date, zt_info, dt_info, zb_info, day_info)

                for code, info in day_info.items():
                    session.add(DailyStock(trade_date=date, code=code, **info))

                sector_count = self._save_sector_index(session, date, ind_board_df, "industry")
                sector_count += self._save_sector_index(session, date, con_board_df, "concept")
                logger.info(f"板块指数数据写入: {sector_count} 条")

                flow_count = self._save_sector_fund_flow(session, date, ind_fund_df, "industry")
                flow_count += self._save_sector_fund_flow(session, date, con_fund_df, "concept")
                logger.info(f"资金流向数据写入: {flow_count} 条")

                if sector_count == 0 or (con_board_df is None or isinstance(con_board_df, Exception)):
                    # 概念板块接口不可用时，直接从资金流向 DataFrame 构造 sector_index
                    supplement_count = await self._save_concept_sector_from_fund_flow_df(session, date, con_fund_df)
                    if supplement_count > 0:
                        logger.info(f"从概念资金流向补充板块指数: {supplement_count} 条")

                index_count = await self._save_index_daily(session, date)
                logger.info(f"指数数据写入: {index_count} 条")

                lhb_count = self._save_dragon_tiger(session, date, lhb_df)
                logger.info(f"龙虎榜数据写入: {lhb_count} 条")

                strong_count = self._save_strong_pool(session, date, strong_df)
                logger.info(f"强势股池数据写入: {strong_count} 条")

                block_count = self._save_block_trade(session, date, block_df, block_detail_df)
                logger.info(f"大宗交易数据写入: {block_count} 条")

                margin_count = self._save_margin_trading(session, date, margin_df)
                logger.info(f"融资融券数据写入: {margin_count} 条")

                await session.commit()
                result["records"] = len(day_info) + len(zt_info) + len(dt_info) + len(zb_info)
                result["status"] = "completed" if not result["errors"] else "completed_with_errors"
                result["message"] = f"下载完成，共 {result['records']} 条记录" + (f"，{len(result['errors'])} 个错误" if result["errors"] else "")
                logger.info(f"{date} 数据下载完成，共 {result['records']} 条记录")

            except Exception as e:
                result["status"] = "failed"
                result["message"] = f"下载失败: {e}"
                result["errors"].append(str(e))
                logger.error(f"下载 {date} 数据失败: {e}")
                try:
                    await session.rollback()
                except Exception:
                    pass

        return result

    async def _get_with_retry(self, fetch_func, name: str):
        last_error = None
        for attempt in range(self.MAX_RETRIES):
            try:
                df = await asyncio.to_thread(fetch_func)
                if df is not None and hasattr(df, '__len__'):
                    logger.info(f"[{name}] 第{attempt+1}次获取成功: {len(df)} 条")
                return df
            except Exception as e:
                last_error = e
                wait = self.RETRY_DELAY * (2 ** attempt)
                logger.warning(f"[{name}] 第{attempt+1}次获取失败: {e}, {wait}s后重试...")
                await asyncio.sleep(wait)
        logger.error(f"[{name}] 全部 {self.MAX_RETRIES} 次重试均失败: {last_error}")
        return last_error

    def _save_limit_records(self, session, date, zt_info, dt_info, zb_info, day_info):
        for code, zt in zt_info.items():
            base = day_info.get(code, {})
            session.add(LimitUpRecord(
                trade_date=date, code=code,
                name=zt.get("name", base.get("name", "")),
                close_change=zt.get("close_change", base.get("close_change")),
                latest_price=zt.get("latest_price", base.get("close_price")),
                amount=zt.get("amount", base.get("amount")),
                float_mv=zt.get("float_mv", base.get("float_mv")),
                turnover_rate=zt.get("turnover_rate", base.get("turnover_rate")),
                first_time=zt.get("first_time"),
                last_time=zt.get("last_time"),
                open_count=zt.get("open_count"),
                consecutive_days=zt.get("consecutive_days"),
                board_info=zt.get("board_info"),
                limit_type=zt.get("limit_type"),
                seal_amount=zt.get("seal_amount"),
                industry=zt.get("industry", base.get("industry")),
            ))

        for code, dt in dt_info.items():
            base = day_info.get(code, {})
            session.add(LimitDownRecord(
                trade_date=date, code=code,
                name=dt.get("name", base.get("name", "")),
                close_change=dt.get("close_change", base.get("close_change")),
                first_time=dt.get("first_time"),
                last_time=dt.get("last_time"),
                consecutive_days=dt.get("consecutive_days"),
                board_info=dt.get("board_info"),
                reason=dt.get("reason"),
                industry=dt.get("industry", base.get("industry")),
                concepts=base.get("concepts"),
            ))

        for code, zb in zb_info.items():
            base = day_info.get(code, {})
            session.add(BrokenBoardRecord(
                trade_date=date, code=code,
                name=zb.get("name", base.get("name", "")),
                close_change=zb.get("close_change", base.get("close_change")),
                limit_price=zb.get("limit_price"),
                amount=zb.get("amount", base.get("amount")),
                turnover_rate=zb.get("turnover_rate", base.get("turnover_rate")),
                amplitude=zb.get("amplitude", base.get("amplitude")),
                open_count=zb.get("open_count"),
                first_time=zb.get("first_time"),
                last_time=zb.get("last_time"),
                board_info=zb.get("board_info"),
                industry=zb.get("industry") or base.get("industry"),
            ))

    def _save_sector_index(self, session, date, df_or_exc, sector_type: str) -> int:
        if isinstance(df_or_exc, Exception):
            logger.warning(f"{sector_type}板块数据获取失败: {df_or_exc}")
            return 0
        if df_or_exc is None or not isinstance(df_or_exc, pd.DataFrame) or df_or_exc.empty:
            logger.warning(f"{sector_type}板块数据为空")
            return 0

        logger.info(f"{sector_type}板块列名: {list(df_or_exc.columns)}")

        name_col = None
        for col in df_or_exc.columns:
            if "名称" in str(col) or "板块" in str(col):
                name_col = col
                break
        if name_col is None:
            logger.warning(f"{sector_type}板块未找到名称列，可用列: {list(df_or_exc.columns)}")
            return 0

        change_col = None
        for col in df_or_exc.columns:
            if "涨跌幅" in str(col) or "涨幅" in str(col):
                change_col = col
                break

        code_col = None
        for col in df_or_exc.columns:
            if "代码" in str(col):
                code_col = col
                break

        up_col = None
        for col in df_or_exc.columns:
            if "上涨" in str(col):
                up_col = col
                break

        down_col = None
        for col in df_or_exc.columns:
            if "下跌" in str(col):
                down_col = col
                break

        count = 0
        for _, row in df_or_exc.iterrows():
            try:
                name = self._safe_str(row.get(name_col, ""))
                if not name:
                    continue
                change = self._safe_float(row.get(change_col)) if change_col else None
                code = self._safe_str(row.get(code_col, "")) if code_col else ""
                if not code:
                    code = f"{sector_type}_{hash(name) & 0xFFFFFF:06x}"

                up_count = self._safe_int(row.get(up_col)) if up_col else 0
                down_count = self._safe_int(row.get(down_col)) if down_col else 0

                session.add(SectorIndex(
                    trade_date=date,
                    code=code,
                    name=name,
                    change_pct=change,
                    type=sector_type,
                    stock_count=(up_count or 0) + (down_count or 0),
                    up_count=up_count or 0,
                    down_count=down_count or 0,
                ))
                count += 1
            except Exception as e:
                logger.warning(f"解析{sector_type}板块数据失败: {e}")
        return count

    async def _supplement_sector_index_from_fund_flow(self, session, date: str, only_type: str = None) -> int:
        count = 0
        try:
            from sqlalchemy import select as sa_select
            stmt = sa_select(SectorFundFlow).where(SectorFundFlow.trade_date == date)
            if only_type:
                stmt = stmt.where(SectorFundFlow.type == only_type)
            result = await session.execute(stmt)
            flows = result.scalars().all()

            for flow in flows:
                session.add(SectorIndex(
                    trade_date=date,
                    code=f"{flow.type}_{hash(flow.name) & 0xFFFFFF:06x}",
                    name=flow.name,
                    change_pct=flow.change_pct,
                    type=flow.type,
                    stock_count=flow.stock_count or 0,
                    up_count=0,
                    down_count=0,
                ))
                count += 1
        except Exception as e:
            logger.warning(f"从资金流向补充板块指数失败: {e}")
        return count

    async def _save_concept_sector_from_fund_flow_df(self, session, date: str, con_fund_df) -> int:
        """直接从概念资金流向 DataFrame 构造 sector_index，避免同事务查询问题"""
        if con_fund_df is None or isinstance(con_fund_df, Exception):
            return 0
        if not isinstance(con_fund_df, pd.DataFrame) or con_fund_df.empty:
            return 0

        # 检查是否已有概念板块数据
        from sqlalchemy import select as sa_select
        existing = (await session.execute(
            sa_select(SectorIndex).where(SectorIndex.trade_date == date, SectorIndex.type == "concept")
        )).scalars().first()
        if existing:
            return 0

        # 复用 _save_sector_fund_flow 的列检测逻辑
        name_col = None
        for col in con_fund_df.columns:
            if "行业" in str(col) or "名称" in str(col) or "板块" in str(col):
                name_col = col
                break
        if name_col is None:
            return 0

        change_col = None
        for col in con_fund_df.columns:
            if "涨跌幅" in str(col) or "涨幅" in str(col) or "今日涨跌幅" in str(col):
                change_col = col
                break

        count_col = None
        for col in con_fund_df.columns:
            if "公司家数" in str(col) or "家数" in str(col):
                count_col = col
                break

        count = 0
        for _, row in con_fund_df.iterrows():
            try:
                name = self._safe_str(row.get(name_col, ""))
                if not name:
                    continue
                change_pct = self._safe_float(row.get(change_col)) if change_col else None
                stock_count = self._safe_int(row.get(count_col)) if count_col else 0
                code = f"concept_{hash(name) & 0xFFFFFF:06x}"
                session.add(SectorIndex(
                    trade_date=date,
                    code=code,
                    name=name,
                    change_pct=change_pct,
                    type="concept",
                    stock_count=stock_count or 0,
                    up_count=0,
                    down_count=0,
                ))
                count += 1
            except Exception as e:
                logger.warning(f"从概念资金流向构造板块指数失败: {e}")
        return count

    def _save_sector_fund_flow(self, session, date, df_or_exc, flow_type: str) -> int:
        if isinstance(df_or_exc, Exception):
            logger.warning(f"{flow_type}资金流向获取失败: {df_or_exc}")
            return 0
        if df_or_exc is None or not isinstance(df_or_exc, pd.DataFrame) or df_or_exc.empty:
            logger.warning(f"{flow_type}资金流向数据为空")
            return 0

        logger.info(f"{flow_type}资金流向列名: {list(df_or_exc.columns)}")

        name_col = None
        for col in df_or_exc.columns:
            if "行业" in str(col) or "名称" in str(col) or "板块" in str(col):
                name_col = col
                break
        if name_col is None:
            logger.warning(f"{flow_type}资金流向未找到名称列")
            return 0

        inflow_col = None
        for col in df_or_exc.columns:
            if "流入资金" in str(col) or "主力流入" in str(col):
                inflow_col = col
                break

        outflow_col = None
        for col in df_or_exc.columns:
            if "流出资金" in str(col) or "主力流出" in str(col):
                outflow_col = col
                break

        net_col = None
        for col in df_or_exc.columns:
            if "净额" in str(col) or "净流入" in str(col):
                net_col = col
                break

        count_col = None
        for col in df_or_exc.columns:
            if "公司家数" in str(col) or "家数" in str(col):
                count_col = col
                break

        change_col = None
        for col in df_or_exc.columns:
            if "涨跌幅" in str(col) or "涨幅" in str(col) or "今日涨跌幅" in str(col):
                change_col = col
                break

        count = 0
        for _, row in df_or_exc.iterrows():
            try:
                name = self._safe_str(row.get(name_col, ""))
                if not name:
                    continue

                inflow = self._safe_float(row.get(inflow_col)) if inflow_col else None
                outflow = self._safe_float(row.get(outflow_col)) if outflow_col else None
                net_inflow = self._safe_float(row.get(net_col)) if net_col else None
                stock_count = self._safe_int(row.get(count_col)) if count_col else None
                change_pct = self._safe_float(row.get(change_col)) if change_col else None

                if inflow is None and outflow is None and net_inflow is not None:
                    inflow = max(net_inflow, 0)
                    outflow = max(-net_inflow, 0)

                session.add(SectorFundFlow(
                    trade_date=date,
                    name=name,
                    type=flow_type,
                    inflow=inflow,
                    outflow=outflow,
                    net_inflow=net_inflow,
                    stock_count=stock_count,
                    change_pct=change_pct,
                ))
                count += 1
            except Exception as e:
                logger.warning(f"解析{flow_type}资金流向失败: {e}")
        return count

    async def _save_index_daily(self, session, date: str) -> int:
        count = 0
        for code, name in INDEX_CODES.items():
            try:
                df = await self._get_with_retry(
                    lambda c=code: ak.index_zh_a_hist(symbol=c, period="daily",
                                                       start_date=date.replace("-", ""),
                                                       end_date=date.replace("-", "")),
                    f"指数行情({name})"
                )
                if isinstance(df, Exception) or df is None or (isinstance(df, pd.DataFrame) and df.empty):
                    continue
                await asyncio.sleep(0.3)

                if isinstance(df, pd.DataFrame) and len(df) > 0:
                    row = df.iloc[-1]
                    session.add(IndexDaily(
                        trade_date=date,
                        code=code,
                        name=name,
                        open_price=self._safe_float(row.get("开盘价", row.get("今开"))),
                        close_price=self._safe_float(row.get("收盘价", row.get("最新价"))),
                        high_price=self._safe_float(row.get("最高价", row.get("最高"))),
                        low_price=self._safe_float(row.get("最低价", row.get("最低"))),
                        change_pct=self._safe_float(row.get("涨跌幅")),
                        turnover_rate=self._safe_float(row.get("换手率")),
                        amount=self._safe_float_div(row.get("成交额"), 1e8),
                        volume=self._safe_float_div(row.get("成交量"), 1e4),
                    ))
                    count += 1
            except Exception as e:
                logger.warning(f"获取指数 {name} 失败: {e}")
        return count

    def _save_dragon_tiger(self, session, date, df_or_exc) -> int:
        if isinstance(df_or_exc, Exception):
            logger.warning(f"龙虎榜数据获取失败: {df_or_exc}")
            return 0
        if df_or_exc is None or not isinstance(df_or_exc, pd.DataFrame) or df_or_exc.empty:
            logger.info("龙虎榜数据为空（可能非交易日）")
            return 0

        logger.info(f"龙虎榜列名: {list(df_or_exc.columns)}")

        count = 0
        seen = set()
        for _, row in df_or_exc.iterrows():
            try:
                code = self._safe_str(row.get("代码", ""))[:6]
                if not code or code in seen:
                    continue
                seen.add(code)

                buy_amount_raw = self._safe_float(row.get("龙虎榜买入额", row.get("买入额")))
                sell_amount_raw = self._safe_float(row.get("龙虎榜卖出额", row.get("卖出额")))
                net_buy_raw = self._safe_float(row.get("龙虎榜净买额", row.get("净买入额")))

                session.add(DragonTigerRecord(
                    trade_date=date,
                    code=code,
                    name=self._safe_str(row.get("名称", "")),
                    close_change=self._safe_float(row.get("涨跌幅")),
                    reason=self._safe_str(row.get("上榜原因", "")),
                    buy_amount=self._safe_float_div(buy_amount_raw, 1e8) if buy_amount_raw else None,
                    sell_amount=self._safe_float_div(sell_amount_raw, 1e8) if sell_amount_raw else None,
                    net_buy=self._safe_float_div(net_buy_raw, 1e8) if net_buy_raw else None,
                    buy_seats=None,
                    sell_seats=None,
                ))
                count += 1
            except Exception as e:
                logger.warning(f"解析龙虎榜数据失败: {e}")
        return count

    def _save_strong_pool(self, session, date, df_or_exc) -> int:
        if isinstance(df_or_exc, Exception):
            logger.warning(f"强势股池数据获取失败: {df_or_exc}")
            return 0
        if df_or_exc is None or not isinstance(df_or_exc, pd.DataFrame) or df_or_exc.empty:
            logger.info("强势股池数据为空")
            return 0

        count = 0
        for _, row in df_or_exc.iterrows():
            try:
                code = self._safe_str(row.get("代码", ""))[:6]
                if not code:
                    continue
                session.add(StrongStockPool(
                    trade_date=date,
                    code=code,
                    name=self._safe_str(row.get("名称", "")),
                    close_change=self._safe_float(row.get("涨跌幅")),
                    latest_price=self._safe_float(row.get("最新价")),
                    amount=self._safe_float_div(row.get("成交额"), 1e8),
                    turnover_rate=self._safe_float(row.get("换手率")),
                    amplitude=self._safe_float(row.get("振幅")),
                    consecutive_up_days=self._safe_int(row.get("连涨天数")),
                    pool_type="强势股",
                    industry=self._safe_str(row.get("所属行业", "")),
                ))
                count += 1
            except Exception as e:
                logger.warning(f"解析强势股池数据失败: {e}")
        return count

    def _save_block_trade(self, session, date, df_or_exc, detail_df_or_exc=None) -> int:
        """保存大宗交易统计数据 + 明细数据"""
        count = 0

        if not isinstance(df_or_exc, Exception) and df_or_exc is not None and isinstance(df_or_exc, pd.DataFrame) and not df_or_exc.empty:
            logger.info(f"大宗交易汇总列名: {list(df_or_exc.columns)}")
            try:
                row = None
                for _, r in df_or_exc.iterrows():
                    trade_date_str = self._safe_str(r.get("交易日期", ""))
                    if date.replace("-", "") in trade_date_str or date in trade_date_str:
                        row = r
                        break
                if row is None and len(df_or_exc) > 0:
                    row = df_or_exc.iloc[0]
                if row is not None:
                    total_amount = self._safe_float_div(row.get("大宗交易成交总额"), 1e8)
                    premium_amount = self._safe_float_div(row.get("溢价成交总额"), 1e8)
                    discount_amount = self._safe_float_div(row.get("折价成交总额"), 1e8)
                    premium_ratio = self._safe_float(row.get("溢价成交总额占比"))
                    discount_ratio = self._safe_float(row.get("折价成交总额占比"))
                    session.add(BlockTrade(
                        trade_date=date,
                        code="TOTAL",
                        name="大宗交易汇总",
                        trade_price=total_amount,
                        close_price=premium_amount,
                        premium_rate=discount_amount,
                        trade_volume=premium_ratio,
                        trade_amount=discount_ratio,
                        buyer="",
                        seller="",
                    ))
                    count += 1
            except Exception as e:
                logger.warning(f"解析大宗交易汇总数据失败: {e}")

        if not isinstance(detail_df_or_exc, Exception) and detail_df_or_exc is not None and isinstance(detail_df_or_exc, pd.DataFrame) and not detail_df_or_exc.empty:
            logger.info(f"大宗交易明细列名: {list(detail_df_or_exc.columns)}")
            seen_codes = set()
            for _, row in detail_df_or_exc.iterrows():
                try:
                    code = self._safe_str(row.get("证券代码", ""))[:6]
                    if not code or code == "TOTAL":
                        continue
                    if code in seen_codes:
                        continue
                    seen_codes.add(code)
                    trade_price = self._safe_float(row.get("成交价"))
                    trade_amount = self._safe_float_div(row.get("成交额"), 1e8)
                    trade_volume = self._safe_float(row.get("成交量"))
                    session.add(BlockTrade(
                        trade_date=date,
                        code=code,
                        name=self._safe_str(row.get("证券简称", "")),
                        trade_price=trade_price,
                        close_price=None,
                        premium_rate=None,
                        trade_volume=trade_volume,
                        trade_amount=trade_amount,
                        buyer=self._safe_str(row.get("买方营业部", "")),
                        seller=self._safe_str(row.get("卖方营业部", "")),
                    ))
                    count += 1
                except Exception as e:
                    logger.warning(f"解析大宗交易明细数据失败: {e}")
        elif isinstance(detail_df_or_exc, Exception):
            logger.warning(f"大宗交易明细数据获取失败: {detail_df_or_exc}")

        return count

    def _save_margin_trading(self, session, date, df_or_exc) -> int:
        """保存融资融券汇总数据（沪市每日汇总）"""
        if isinstance(df_or_exc, Exception):
            logger.warning(f"融资融券数据获取失败: {df_or_exc}")
            return 0
        if df_or_exc is None or not isinstance(df_or_exc, pd.DataFrame) or df_or_exc.empty:
            logger.info("融资融券数据为空")
            return 0

        logger.info(f"融资融券列名: {list(df_or_exc.columns)}")

        try:
            # stock_margin_sse 返回按日期的汇总行
            row = None
            for _, r in df_or_exc.iterrows():
                trade_date_str = self._safe_str(r.get("信用交易日期", ""))
                if date.replace("-", "") in trade_date_str or date in trade_date_str:
                    row = r
                    break

            if row is None and len(df_or_exc) > 0:
                row = df_or_exc.iloc[0]

            if row is None:
                return 0

            rz_balance = self._safe_float(row.get("融资余额"))
            rz_buy = self._safe_float(row.get("融资买入额"))
            rq_balance = self._safe_float(row.get("融券余量金额"))
            rq_sell = self._safe_float(row.get("融券卖出量"))
            rzrq_balance = self._safe_float(row.get("融资融券余额"))

            # 转换为亿元
            if rz_balance is not None:
                rz_balance = round(rz_balance / 1e8, 2)
            if rz_buy is not None:
                rz_buy = round(rz_buy / 1e8, 2)
            if rq_balance is not None:
                rq_balance = round(rq_balance / 1e8, 2)
            if rzrq_balance is not None:
                rzrq_balance = round(rzrq_balance / 1e8, 2)
            # rq_sell 是股数，转为万手
            if rq_sell is not None:
                rq_sell = round(rq_sell / 1e4, 2)

            session.add(MarginTrading(
                trade_date=date,
                code="TOTAL",
                name="沪市融资融券汇总",
                rz_buy=rz_buy,
                rq_sell=rq_sell,
                rz_balance=rz_balance,
                rq_balance=rq_balance,
                rzrq_balance=rzrq_balance,
            ))
            return 1
        except Exception as e:
            logger.warning(f"解析融资融券数据失败: {e}")
            return 0

    def _backfill_industry(self, day_info: dict, zt_info: dict, dt_info: dict):
        for code, info in zt_info.items():
            if code in day_info and info.get("industry") and not day_info[code].get("industry"):
                day_info[code]["industry"] = info["industry"]
        for code, info in dt_info.items():
            if code in day_info and info.get("industry") and not day_info[code].get("industry"):
                day_info[code]["industry"] = info["industry"]

    async def get_stock_info(self, symbol: str) -> dict:
        def _fetch():
            df = ak.stock_individual_info_em(symbol=symbol)
            return {row["item"]: row["value"] for _, row in df.iterrows()}
        try:
            return await asyncio.to_thread(_fetch)
        except Exception as e:
            logger.warning(f"获取个股信息失败 {symbol}: {e}")
            return {}

    def _parse_spot_data(self, df: pd.DataFrame) -> dict:
        result = {}
        for _, row in df.iterrows():
            try:
                code = str(row.get("代码", ""))[:6]
                if not code or not code.startswith(("0", "3", "6")):
                    continue

                pre_close = self._safe_float(row.get("昨收"))
                close_price = self._safe_float(row.get("最新价"))
                open_price = self._safe_float(row.get("今开"))
                high_price = self._safe_float(row.get("最高"))
                low_price = self._safe_float(row.get("最低"))

                result[code] = {
                    "name": str(row.get("名称", "")),
                    "pre_close": pre_close,
                    "open_price": open_price,
                    "close_price": close_price,
                    "high_price": high_price,
                    "low_price": low_price,
                    "open_change": self._safe_pct(open_price, pre_close),
                    "close_change": self._safe_float(row.get("涨跌幅")),
                    "high_change": self._safe_pct(high_price, pre_close),
                    "low_change": self._safe_pct(low_price, pre_close),
                    "ma5": None, "ma10": None, "ma20": None,
                    "volume": self._safe_float_div(row.get("成交量"), 1e6),
                    "amount": self._safe_float_div(row.get("成交额"), 1e8),
                    "float_mv": self._safe_float_div(row.get("流通市值"), 1e8),
                    "total_mv": self._safe_float_div(row.get("总市值"), 1e8),
                    "turnover_rate": self._safe_float(row.get("换手率")),
                    "amplitude": self._safe_float(row.get("振幅")),
                    "max_gain": self._safe_pct(close_price, low_price) if close_price and low_price else None,
                    "max_loss": self._safe_pct(close_price, high_price) if close_price and high_price else None,
                    "industry": "",
                    "concepts": "",
                    "popularity": -1,
                    "auction_volume": None,
                }
            except Exception as e:
                logger.warning(f"解析行情数据失败 {row.get('代码', '?')}: {e}")
        return result

    def _convert_sina_spot_to_em(self, df: pd.DataFrame) -> pd.DataFrame:
        rename_map = {
            "代码": "代码", "名称": "名称", "最新价": "最新价",
            "涨跌额": "涨跌额", "涨跌幅": "涨跌幅", "昨收": "昨收",
            "今开": "今开", "最高": "最高", "最低": "最低",
            "成交量": "成交量", "成交额": "成交额",
        }
        result = df.rename(columns=rename_map)
        result["代码"] = result["代码"].astype(str).str.extract(r"(\d{6})")[0]
        for col in ["换手率", "振幅", "流通市值", "总市值"]:
            if col not in result.columns:
                result[col] = None
        result = result.dropna(subset=["代码"])
        result = result[result["代码"].str.startswith(("0", "3", "6"))]
        return result

    def _convert_ths_industry_board(self, df: pd.DataFrame) -> pd.DataFrame:
        result = pd.DataFrame()
        result["板块名称"] = df["板块"]
        result["涨跌幅"] = df["涨跌幅"]
        result["板块代码"] = ""
        result["上涨家数"] = df.get("上涨家数", 0)
        result["下跌家数"] = df.get("下跌家数", 0)
        return result

    def _parse_limit_up(self, df) -> dict:
        if df is None or (isinstance(df, pd.DataFrame) and df.empty):
            return {}
        result = {}
        for _, row in df.iterrows():
            try:
                code = str(row.get("代码", ""))[:6]
                if not code:
                    continue

                seal_amount_raw = self._safe_float(row.get("封板资金"))
                consecutive_days = self._safe_int(row.get("连板数"))
                open_count = self._safe_int(row.get("炸板次数"))

                board_info_raw = row.get("涨停统计", "")
                board_info = self._safe_str(board_info_raw) if board_info_raw else (
                    f"{consecutive_days}连板" if consecutive_days else ""
                )

                result[code] = {
                    "name": str(row.get("名称", "")),
                    "close_change": self._safe_float(row.get("涨跌幅")),
                    "latest_price": self._safe_float(row.get("最新价")),
                    "amount": self._safe_float_div(row.get("成交额"), 1e8),
                    "float_mv": self._safe_float_div(row.get("流通市值"), 1e8),
                    "turnover_rate": self._safe_float(row.get("换手率")),
                    "first_time": self._safe_str(row.get("首次封板时间")),
                    "last_time": self._safe_str(row.get("最后封板时间")),
                    "open_count": open_count,
                    "consecutive_days": consecutive_days,
                    "board_info": board_info,
                    "limit_type": "涨停" if (open_count or 0) == 0 else "炸板回封",
                    "seal_amount": seal_amount_raw / 1e8 if seal_amount_raw else None,
                    "industry": self._safe_str(row.get("所属行业")),
                }
            except Exception as e:
                logger.warning(f"解析涨停数据失败: {e}")
        return result

    def _parse_limit_down(self, df) -> dict:
        if df is None or (isinstance(df, pd.DataFrame) and df.empty):
            return {}
        result = {}
        for _, row in df.iterrows():
            try:
                code = str(row.get("代码", ""))[:6]
                if not code:
                    continue

                consecutive_days = self._safe_int(row.get("连续跌停"))
                board_info_raw = row.get("跌停统计", "")
                board_info = self._safe_str(board_info_raw) if board_info_raw else (
                    f"{consecutive_days}连跌停" if consecutive_days else ""
                )

                result[code] = {
                    "name": str(row.get("名称", "")),
                    "close_change": self._safe_float(row.get("涨跌幅")),
                    "first_time": self._safe_str(row.get("首次跌停")),
                    "last_time": self._safe_str(row.get("最后跌停")),
                    "consecutive_days": consecutive_days,
                    "board_info": board_info,
                    "reason": "",
                    "industry": self._safe_str(row.get("所属行业", "")),
                }
            except Exception as e:
                logger.warning(f"解析跌停数据失败: {e}")
        return result

    def _parse_broken_board(self, df) -> dict:
        if df is None or (isinstance(df, pd.DataFrame) and df.empty):
            return {}
        result = {}
        for _, row in df.iterrows():
            try:
                code = str(row.get("代码", ""))[:6]
                if not code:
                    continue
                board_info_raw = row.get("涨停统计", "")
                board_info = self._safe_str(board_info_raw) if board_info_raw else ""
                result[code] = {
                    "name": str(row.get("名称", "")),
                    "close_change": self._safe_float(row.get("涨跌幅")),
                    "limit_price": self._safe_float(row.get("涨停价")),
                    "amount": self._safe_float_div(row.get("成交额"), 1e8),
                    "turnover_rate": self._safe_float(row.get("换手率")),
                    "amplitude": self._safe_float(row.get("振幅")),
                    "open_count": self._safe_int(row.get("炸板次数")),
                    "first_time": self._safe_str(row.get("首次封板时间")),
                    "last_time": self._safe_str(row.get("最后封板时间")),
                    "board_info": board_info,
                    "industry": self._safe_str(row.get("所属行业", "")),
                }
            except Exception as e:
                logger.warning(f"解析炸板数据失败: {e}")
        return result

    @staticmethod
    def _safe_float(val) -> Optional[float]:
        if val is None or val == "--" or val == "nan" or (isinstance(val, float) and pd.isna(val)):
            return None
        try:
            return float(Decimal(str(val)).quantize(Decimal("0.00"), rounding=ROUND_HALF_UP))
        except (ValueError, TypeError):
            return None

    @staticmethod
    def _safe_int(val) -> Optional[int]:
        if val is None or val == "--" or val == "nan" or (isinstance(val, float) and pd.isna(val)):
            return None
        try:
            return int(float(val))
        except (ValueError, TypeError):
            return None

    @staticmethod
    def _safe_str(val) -> str:
        if val is None or (isinstance(val, float) and pd.isna(val)):
            return ""
        return str(val).strip()

    @staticmethod
    def _safe_float_div(val, divisor: float) -> Optional[float]:
        f = DataDownloader._safe_float(val)
        return round(f / divisor, 2) if f is not None else None

    @staticmethod
    def _safe_pct(price, base) -> Optional[float]:
        if price is not None and base and base != 0:
            return round((price - base) / base * 100, 2)
        return None

    @staticmethod
    def get_previous_day(date: str, delta: int = -1) -> str:
        d = datetime.strptime(date, "%Y-%m-%d") + timedelta(days=delta)
        return d.strftime("%Y-%m-%d")


data_downloader = DataDownloader()
