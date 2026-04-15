"""数据分析服务 — 全部从数据库读取"""
import json
from collections import defaultdict, Counter
from typing import Optional

from loguru import logger
from sqlalchemy import select

from app.database import async_session
from app.models import (
    DailyStock, LimitUpRecord, LimitDownRecord, BrokenBoardRecord,
    SectorIndex, SectorFundFlow, IndexDaily, DragonTigerRecord,
    MarginTrading, StrongStockPool, BlockTrade,
)
from app.config import settings


class AnalysisService:
    """数据分析服务 — 全部从数据库读取"""

    async def get_market_overview(self, date: str) -> dict:
        async with async_session() as session:
            stocks = (await session.execute(
                select(DailyStock).where(DailyStock.trade_date == date)
            )).scalars().all()

            limit_up_records = (await session.execute(
                select(LimitUpRecord).where(LimitUpRecord.trade_date == date)
            )).scalars().all()

            limit_down_records = (await session.execute(
                select(LimitDownRecord).where(LimitDownRecord.trade_date == date)
            )).scalars().all()

            total = len(stocks)
            if not total:
                return {
                    "date": date, "total": 0,
                    "up_count": 0, "down_count": 0, "flat_count": 0,
                    "limit_up_count": 0, "limit_down_count": 0,
                    "up_ratio": 0, "avg_change": 0,
                }

            up = down = flat = 0
            total_change = 0.0
            limit_up_codes = {r.code for r in limit_up_records}
            limit_down_codes = {r.code for r in limit_down_records}

            for s in stocks:
                change = s.close_change or 0
                total_change += change
                if change > 0:
                    up += 1
                elif change < 0:
                    down += 1
                else:
                    flat += 1

            return {
                "date": date,
                "total": total,
                "up_count": up,
                "down_count": down,
                "flat_count": flat,
                "limit_up_count": len(limit_up_codes),
                "limit_down_count": len(limit_down_codes),
                "up_ratio": round(up / total * 100, 2) if total > 0 else 0,
                "avg_change": round(total_change / total, 2) if total > 0 else 0,
            }

    async def get_limit_up_analysis(self, date: str) -> dict:
        async with async_session() as session:
            limit_ups = (await session.execute(
                select(LimitUpRecord).where(LimitUpRecord.trade_date == date)
            )).scalars().all()

            broken_boards = (await session.execute(
                select(BrokenBoardRecord).where(BrokenBoardRecord.trade_date == date)
            )).scalars().all()

            type_counter = Counter()
            industry_counter = Counter()

            limit_up_list = []
            for zt in limit_ups:
                type_counter[zt.limit_type or "其他"] += 1
                if zt.industry:
                    industry_counter[zt.industry.split(";")[0]] += 1
                limit_up_list.append({
                    "code": zt.code, "name": zt.name, "close_change": zt.close_change,
                    "latest_price": zt.latest_price, "amount": zt.amount,
                    "float_mv": zt.float_mv, "turnover_rate": zt.turnover_rate,
                    "first_time": zt.first_time, "last_time": zt.last_time,
                    "open_count": zt.open_count, "consecutive_days": zt.consecutive_days,
                    "board_info": zt.board_info,
                    "limit_type": zt.limit_type, "seal_amount": zt.seal_amount,
                    "industry": zt.industry,
                })

            broken_list = []
            for zb in broken_boards:
                broken_list.append({
                    "code": zb.code, "name": zb.name, "close_change": zb.close_change,
                    "limit_price": zb.limit_price, "amount": zb.amount,
                    "turnover_rate": zb.turnover_rate, "amplitude": zb.amplitude,
                    "first_time": zb.first_time, "open_count": zb.open_count,
                    "last_time": zb.last_time, "board_info": zb.board_info,
                    "industry": zb.industry,
                })

            return {
                "date": date,
                "limit_up_count": len(limit_ups),
                "broken_board_count": len(broken_boards),
                "limit_up_by_type": dict(type_counter.most_common(10)),
                "limit_up_by_industry": dict(industry_counter.most_common(10)),
                "limit_up_list": limit_up_list,
                "broken_board_list": broken_list,
            }

    async def get_limit_down_analysis(self, date: str) -> dict:
        async with async_session() as session:
            limit_downs = (await session.execute(
                select(LimitDownRecord).where(LimitDownRecord.trade_date == date)
            )).scalars().all()

            return {
                "date": date,
                "limit_down_count": len(limit_downs),
                "limit_down_list": [{
                    "code": ld.code, "name": ld.name, "close_change": ld.close_change,
                    "first_time": ld.first_time, "last_time": ld.last_time,
                    "consecutive_days": ld.consecutive_days, "board_info": ld.board_info,
                    "reason": ld.reason, "industry": ld.industry, "concepts": ld.concepts,
                } for ld in limit_downs],
            }

    async def get_sector_statistics(self, date: str, top_n: int = 20) -> dict:
        async with async_session() as session:
            sectors = (await session.execute(
                select(SectorIndex).where(SectorIndex.trade_date == date)
            )).scalars().all()

            industry_stats = []
            concept_stats = []

            for s in sectors:
                item = {
                    "name": s.name,
                    "avg_change": s.change_pct or 0,
                    "stock_count": s.stock_count or 0,
                    "type": s.type,
                }
                if s.type == "industry":
                    industry_stats.append(item)
                elif s.type == "concept":
                    concept_stats.append(item)

            # 分别判断行业/概念板块是否需要从资金流向补充
            need_industry = not industry_stats
            need_concept = not concept_stats

            if need_industry or need_concept:
                flows = (await session.execute(
                    select(SectorFundFlow).where(SectorFundFlow.trade_date == date)
                )).scalars().all()

                for f in flows:
                    item = {
                        "name": f.name,
                        "avg_change": f.change_pct or 0,
                        "stock_count": f.stock_count or 0,
                        "type": f.type,
                    }
                    if f.type == "industry" and need_industry:
                        industry_stats.append(item)
                    elif f.type == "concept" and need_concept:
                        concept_stats.append(item)

            industry_stats.sort(key=lambda x: x["avg_change"], reverse=True)
            concept_stats.sort(key=lambda x: x["avg_change"], reverse=True)

            return {
                "date": date,
                "top_industries": industry_stats[:top_n],
                "top_concepts": concept_stats[:top_n],
                "bottom_industries": list(reversed(industry_stats[-top_n:])) if len(industry_stats) >= top_n else list(reversed(industry_stats)),
                "bottom_concepts": list(reversed(concept_stats[-top_n:])) if len(concept_stats) >= top_n else list(reversed(concept_stats)),
            }

    async def get_capital_flow(self, date: str, top_n: int = 20) -> dict:
        async with async_session() as session:
            flows = (await session.execute(
                select(SectorFundFlow).where(SectorFundFlow.trade_date == date)
            )).scalars().all()

            total_inflow = 0.0
            total_outflow = 0.0
            industry_flow = []
            concept_flow = []

            for f in flows:
                inflow = f.inflow or 0
                outflow = f.outflow or 0
                total_inflow += inflow
                total_outflow += outflow

                item = {
                    "name": f.name,
                    "type": f.type,
                    "inflow": round(inflow, 2),
                    "outflow": round(outflow, 2),
                    "net_inflow": round(f.net_inflow or 0, 2),
                    "stock_count": f.stock_count or 0,
                }
                if f.type == "industry":
                    industry_flow.append(item)
                elif f.type == "concept":
                    concept_flow.append(item)

            industry_flow.sort(key=lambda x: x["net_inflow"], reverse=True)
            concept_flow.sort(key=lambda x: x["net_inflow"], reverse=True)

            return {
                "date": date,
                "total_inflow": round(total_inflow, 2),
                "total_outflow": round(total_outflow, 2),
                "net_inflow": round(total_inflow - total_outflow, 2),
                "industry_flow": industry_flow[:top_n],
                "concept_flow": concept_flow[:top_n],
            }

    async def get_index_quotes(self, date: str) -> list:
        async with async_session() as session:
            indices = (await session.execute(
                select(IndexDaily).where(IndexDaily.trade_date == date)
            )).scalars().all()

            return [
                {
                    "code": idx.code,
                    "name": idx.name,
                    "open_price": idx.open_price,
                    "close_price": idx.close_price,
                    "high_price": idx.high_price,
                    "low_price": idx.low_price,
                    "change_pct": idx.change_pct,
                    "amount": idx.amount,
                    "volume": idx.volume,
                }
                for idx in indices
            ]

    async def get_dragon_tiger(self, date: str) -> dict:
        async with async_session() as session:
            records = (await session.execute(
                select(DragonTigerRecord).where(DragonTigerRecord.trade_date == date)
            )).scalars().all()

            items = []
            total_buy = 0.0
            total_sell = 0.0
            for r in records:
                buy_amt = r.buy_amount or 0
                sell_amt = r.sell_amount or 0
                total_buy += buy_amt
                total_sell += sell_amt

                buy_seats = json.loads(r.buy_seats) if r.buy_seats else []
                sell_seats = json.loads(r.sell_seats) if r.sell_seats else []

                items.append({
                    "code": r.code,
                    "name": r.name,
                    "close_change": r.close_change,
                    "reason": r.reason,
                    "buy_amount": buy_amt,
                    "sell_amount": sell_amt,
                    "net_buy": r.net_buy or 0,
                    "buy_seats": buy_seats,
                    "sell_seats": sell_seats,
                })

            items.sort(key=lambda x: x["net_buy"], reverse=True)

            return {
                "date": date,
                "count": len(items),
                "total_buy": round(total_buy, 2),
                "total_sell": round(total_sell, 2),
                "total_net_buy": round(total_buy - total_sell, 2),
                "list": items,
            }

    async def get_margin_trading(self, date: str, top_n: int = 20) -> dict:
        async with async_session() as session:
            records = (await session.execute(
                select(MarginTrading).where(MarginTrading.trade_date == date)
            )).scalars().all()

            if not records:
                return {"date": date, "has_data": False}

            # 区分汇总记录和个股记录
            summary_records = [r for r in records if r.code == "TOTAL"]
            stock_records = [r for r in records if r.code != "TOTAL"]

            # 汇总数据
            total_rz_balance = sum(r.rz_balance or 0 for r in records)
            total_rq_balance = sum(r.rq_balance or 0 for r in records)
            total_rz_buy = sum(r.rz_buy or 0 for r in records)
            total_rq_sell = sum(r.rq_sell or 0 for r in records)
            total_rzrq_balance = round(total_rz_balance + total_rq_balance, 2)

            # 个股排行
            stock_items = [
                {
                    "code": r.code,
                    "name": r.name,
                    "rz_buy": r.rz_buy,
                    "rq_sell": r.rq_sell,
                    "rz_balance": r.rz_balance,
                    "rq_balance": r.rq_balance,
                    "rzrq_balance": r.rzrq_balance,
                }
                for r in stock_records
            ]
            stock_items.sort(key=lambda x: x["rzrq_balance"] or 0, reverse=True)

            # 融资买入TOP10
            rz_buy_top = sorted(stock_items, key=lambda x: x["rz_buy"] or 0, reverse=True)[:10]
            # 融券卖出TOP10
            rq_sell_top = sorted(stock_items, key=lambda x: x["rq_sell"] or 0, reverse=True)[:10]

            return {
                "date": date,
                "has_data": True,
                "total_rz_balance": round(total_rz_balance, 2),
                "total_rq_balance": round(total_rq_balance, 2),
                "total_rzrq_balance": total_rzrq_balance,
                "total_rz_buy": round(total_rz_buy, 2),
                "total_rq_sell": round(total_rq_sell, 2),
                "rz_ratio": round(total_rz_balance / (total_rzrq_balance or 1) * 100, 1),
                "rq_ratio": round(total_rq_balance / (total_rzrq_balance or 1) * 100, 1),
                "count": len(stock_items),
                "list": stock_items[:top_n],
                "rz_buy_top": rz_buy_top,
                "rq_sell_top": rq_sell_top,
            }

    async def get_strong_pool(self, date: str) -> dict:
        async with async_session() as session:
            records = (await session.execute(
                select(StrongStockPool).where(StrongStockPool.trade_date == date)
            )).scalars().all()

            items = [
                {
                    "code": r.code,
                    "name": r.name,
                    "close_change": r.close_change,
                    "latest_price": r.latest_price,
                    "amount": r.amount,
                    "turnover_rate": r.turnover_rate,
                    "industry": r.industry or "",
                }
                for r in records
            ]
            items.sort(key=lambda x: x["close_change"] or 0, reverse=True)

            # 统计分析
            total_count = len(items)
            if total_count == 0:
                return {"date": date, "count": 0, "list": []}

            total_amount = round(sum(r["amount"] or 0 for r in items), 2)
            avg_change = round(sum(r["close_change"] or 0 for r in items) / total_count, 2)
            avg_turnover = round(sum(r["turnover_rate"] or 0 for r in items) / total_count, 2)

            # 涨幅分布
            up_count = sum(1 for r in items if (r["close_change"] or 0) >= 9.9)
            mid_count = sum(1 for r in items if 5 <= (r["close_change"] or 0) < 9.9)
            low_count = total_count - up_count - mid_count

            # 行业分布
            industry_map = {}
            for r in items:
                ind = r["industry"] or "其他"
                industry_map[ind] = industry_map.get(ind, 0) + 1
            industry_dist = sorted(industry_map.items(), key=lambda x: x[1], reverse=True)
            # 取前10个行业，其余归为"其他"
            if len(industry_dist) > 10:
                top_industries = industry_dist[:10]
                other_count = sum(c for _, c in industry_dist[10:])
                top_industries.append(("其他", other_count))
            else:
                top_industries = industry_dist

            # 涨幅TOP10
            change_top = [
                {"code": r["code"], "name": r["name"], "close_change": r["close_change"], "industry": r["industry"]}
                for r in items[:10]
            ]

            # 成交额TOP10
            amount_sorted = sorted(items, key=lambda x: x["amount"] or 0, reverse=True)
            amount_top = [
                {"code": r["code"], "name": r["name"], "amount": r["amount"], "close_change": r["close_change"]}
                for r in amount_sorted[:10]
            ]

            return {
                "date": date,
                "count": total_count,
                "total_amount": total_amount,
                "avg_change": avg_change,
                "avg_turnover": avg_turnover,
                "up_count": up_count,
                "mid_count": mid_count,
                "low_count": low_count,
                "industry_dist": [{"name": k, "value": v} for k, v in top_industries],
                "change_top": change_top,
                "amount_top": amount_top,
                "list": items,
            }

    async def get_block_trade(self, date: str) -> dict:
        async with async_session() as session:
            records = (await session.execute(
                select(BlockTrade).where(BlockTrade.trade_date == date)
            )).scalars().all()

            if not records:
                return {"date": date, "count": 0, "total_amount": 0, "list": [], "has_data": False}

            # 分离汇总和明细
            summary = None
            detail_records = []
            for r in records:
                if r.code == "TOTAL":
                    summary = r
                else:
                    detail_records.append(r)

            # 构建明细列表
            items = [
                {
                    "code": r.code,
                    "name": r.name,
                    "trade_price": r.trade_price,
                    "close_price": r.close_price,
                    "premium_rate": r.premium_rate,
                    "trade_volume": r.trade_volume,
                    "trade_amount": r.trade_amount,
                    "buyer": r.buyer,
                    "seller": r.seller,
                }
                for r in detail_records
            ]
            items.sort(key=lambda x: x["trade_amount"] or 0, reverse=True)

            # 优先从汇总获取统计数据
            if summary:
                total_amount = summary.trade_price or 0
                premium_amount = summary.close_price or 0
                discount_amount = summary.premium_rate or 0
                flat_amount = round(total_amount - premium_amount - discount_amount, 2)
                premium_ratio = summary.trade_volume
                discount_ratio = summary.trade_amount
                flat_ratio = round(100 - (premium_ratio or 0) - (discount_ratio or 0), 1)
            elif items:
                # 无汇总时从明细计算
                total_amount = round(sum(i["trade_amount"] or 0 for i in items), 2)
                premium_items = [i for i in items if (i["premium_rate"] or 0) > 0.01]
                discount_items = [i for i in items if (i["premium_rate"] or 0) < -0.01]
                flat_items = [i for i in items if i["premium_rate"] is not None and -0.01 <= (i["premium_rate"] or 0) <= 0.01]
                premium_amount = round(sum(i["trade_amount"] or 0 for i in premium_items), 2)
                discount_amount = round(sum(i["trade_amount"] or 0 for i in discount_items), 2)
                flat_amount = round(sum(i["trade_amount"] or 0 for i in flat_items), 2)
                premium_ratio = round(premium_amount / (total_amount or 1) * 100, 1)
                discount_ratio = round(discount_amount / (total_amount or 1) * 100, 1)
                flat_ratio = round(flat_amount / (total_amount or 1) * 100, 1)
            else:
                total_amount = premium_amount = discount_amount = flat_amount = 0
                premium_ratio = discount_ratio = flat_ratio = 0

            return {
                "date": date,
                "has_data": True,
                "count": len(items),
                "total_amount": total_amount,
                "premium_amount": premium_amount,
                "discount_amount": discount_amount,
                "flat_amount": flat_amount,
                "premium_ratio": premium_ratio,
                "discount_ratio": discount_ratio,
                "flat_ratio": flat_ratio,
                "list": items,
                "amount_top": items[:10],
            }

    async def get_market_sentiment(self, date: str) -> dict:
        async with async_session() as session:
            stocks = (await session.execute(
                select(DailyStock).where(DailyStock.trade_date == date)
            )).scalars().all()

            limit_ups = (await session.execute(
                select(LimitUpRecord).where(LimitUpRecord.trade_date == date)
            )).scalars().all()

            limit_downs = (await session.execute(
                select(LimitDownRecord).where(LimitDownRecord.trade_date == date)
            )).scalars().all()

            if not stocks:
                return {"date": date, "has_data": False}

            total = len(stocks)
            up = sum(1 for s in stocks if (s.close_change or 0) > 0)
            down = sum(1 for s in stocks if (s.close_change or 0) < 0)
            flat = total - up - down
            up_ratio = round(up / total * 100, 2) if total > 0 else 0

            avg_change = round(sum(s.close_change or 0 for s in stocks) / total, 2) if total > 0 else 0

            limit_up_count = len(limit_ups)
            limit_down_count = len(limit_downs)

            # 市场宽度：涨幅超3%的股票占比（表示市场实质上涨的广度）
            above_3pct = sum(1 for s in stocks if (s.close_change or 0) > 3)
            market_breadth = round(above_3pct / total * 100, 2) if total > 0 else 0

            # 平均成交额（亿元）
            avg_amount = round(sum(s.amount or 0 for s in stocks) / total, 2) if total > 0 else 0

            zt_dt_ratio = round(limit_up_count / max(limit_down_count, 1), 2) if limit_down_count > 0 else float(limit_up_count)

            fear_greed = 50
            fear_greed += (up_ratio - 50) * 0.3
            fear_greed += min(avg_change * 10, 15)
            fear_greed += min(zt_dt_ratio * 2, 10) if zt_dt_ratio > 0 else max(zt_dt_ratio * 2, -10)
            fear_greed += (market_breadth - 10) * 0.3
            fear_greed = max(0, min(100, round(fear_greed)))

            if fear_greed >= 80:
                sentiment_label = "极度贪婪"
                sentiment_color = "#f56c6c"
            elif fear_greed >= 60:
                sentiment_label = "偏贪婪"
                sentiment_color = "#e6a23c"
            elif fear_greed >= 40:
                sentiment_label = "中性"
                sentiment_color = "#909399"
            elif fear_greed >= 20:
                sentiment_label = "偏恐惧"
                sentiment_color = "#409eff"
            else:
                sentiment_label = "极度恐惧"
                sentiment_color = "#67c23a"

            return {
                "date": date,
                "has_data": True,
                "fear_greed_index": fear_greed,
                "sentiment_label": sentiment_label,
                "sentiment_color": sentiment_color,
                "up_ratio": up_ratio,
                "avg_change": avg_change,
                "avg_amount": avg_amount,
                "limit_up_count": limit_up_count,
                "limit_down_count": limit_down_count,
                "zt_dt_ratio": zt_dt_ratio,
                "market_breadth": market_breadth,
                "above_3pct": above_3pct,
                "total_stocks": total,
            }

    async def search_stocks(self, date: str, keyword: str = "", industry: str = "",
                            min_change: float = None, max_change: float = None,
                            sort_by: str = "close_change", sort_order: str = "desc",
                            limit: int = 100) -> dict:
        async with async_session() as session:
            stmt = select(DailyStock).where(DailyStock.trade_date == date)

            if keyword:
                stmt = stmt.where(
                    (DailyStock.code.contains(keyword)) |
                    (DailyStock.name.contains(keyword)) |
                    (DailyStock.industry.contains(keyword)) |
                    (DailyStock.concepts.contains(keyword))
                )
            if industry:
                stmt = stmt.where(DailyStock.industry.contains(industry))
            if min_change is not None:
                stmt = stmt.where(DailyStock.close_change >= min_change)
            if max_change is not None:
                stmt = stmt.where(DailyStock.close_change <= max_change)

            sort_col = getattr(DailyStock, sort_by, DailyStock.close_change)
            if sort_order == "asc":
                stmt = stmt.order_by(sort_col.asc())
            else:
                stmt = stmt.order_by(sort_col.desc())

            stmt = stmt.limit(limit)
            stocks = (await session.execute(stmt)).scalars().all()

            # 后台异步补充行业信息（不阻塞搜索响应）
            need_industry = [s for s in stocks if not s.industry]
            if need_industry:
                import asyncio
                asyncio.create_task(self._backfill_industries(need_industry[:30]))

            return {
                "date": date,
                "total": len(stocks),
                "stocks": [{
                    "code": s.code, "name": s.name,
                    "close_change": s.close_change, "open_change": s.open_change,
                    "high_change": s.high_change, "low_change": s.low_change,
                    "close_price": s.close_price, "open_price": s.open_price,
                    "high_price": s.high_price, "low_price": s.low_price,
                    "volume": s.volume, "amount": s.amount,
                    "industry": s.industry,
                } for s in stocks],
            }

    async def _backfill_industries(self, stocks: list):
        """后台异步补充行业信息，不阻塞主流程"""
        import akshare as ak
        import asyncio
        import os
        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        updated = 0
        async with async_session() as session:
            for s_info in stocks:
                try:
                    profile_df = await asyncio.to_thread(ak.stock_profile_cninfo, symbol=s_info.code)
                    if profile_df is not None and not profile_df.empty:
                        ind = str(profile_df.iloc[0].get("所属行业", ""))
                        if ind and ind != "None":
                            # 重新查询并更新
                            db_stock = (await session.execute(
                                select(DailyStock).where(
                                    DailyStock.trade_date == s_info.trade_date,
                                    DailyStock.code == s_info.code
                                )
                            )).scalar_one_or_none()
                            if db_stock:
                                db_stock.industry = ind
                                updated += 1
                    await asyncio.sleep(0.3)
                except Exception:
                    await asyncio.sleep(0.1)

            if updated > 0:
                await session.commit()
                logger.info(f"后台补充了 {updated} 只股票的行业信息")

    async def get_available_dates(self) -> list:
        async with async_session() as session:
            dates = set()

            for table in [DailyStock, LimitUpRecord, SectorFundFlow]:
                result = await session.execute(
                    select(table.trade_date).distinct()
                )
                for r in result.all():
                    dates.add(r[0])

            return sorted(dates, reverse=True)

    async def get_stock_kline(self, code: str, period: str = "daily", limit: int = 120) -> dict:
        import akshare as ak
        import asyncio
        import os
        import pandas as pd

        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        df = None

        # 1. 优先尝试东方财富接口
        try:
            period_map = {"daily": "daily", "weekly": "weekly", "monthly": "monthly"}
            ak_period = period_map.get(period, "daily")
            df = await asyncio.to_thread(
                ak.stock_zh_a_hist, symbol=code, period=ak_period,
                start_date="", end_date="", adjust="qfq"
            )
        except Exception as e:
            logger.warning(f"东方财富K线接口不可用 {code}: {e}")

        # 2. 东方财富失败，使用新浪接口（仅支持日线，周线/月线从日线聚合）
        if df is None or (hasattr(df, 'empty') and df.empty):
            try:
                # 新浪接口需要 sz000001 / sh600000 格式
                prefix = "sh" if code.startswith("6") else "sz"
                sina_symbol = f"{prefix}{code}"
                df = await asyncio.to_thread(
                    ak.stock_zh_a_daily, symbol=sina_symbol,
                    start_date="19900101", end_date="21000101", adjust="qfq"
                )
                if df is not None and not df.empty:
                    # 新浪列名: date, open, high, low, close, volume, amount, outstanding_share, turnover
                    # 如果需要周线/月线，从日线聚合
                    if period in ("weekly", "monthly") and "date" in df.columns:
                        df["date"] = pd.to_datetime(df["date"])
                        df = df.set_index("date")
                        if period == "weekly":
                            df = df.resample("W").agg({
                                "open": "first", "high": "max", "low": "min",
                                "close": "last", "volume": "sum", "amount": "sum",
                                "turnover": "mean",
                            }).dropna()
                        elif period == "monthly":
                            df = df.resample("ME").agg({
                                "open": "first", "high": "max", "low": "min",
                                "close": "last", "volume": "sum", "amount": "sum",
                                "turnover": "mean",
                            }).dropna()
                        df = df.reset_index()
            except Exception as e:
                logger.warning(f"新浪K线接口也不可用 {code}: {e}")
                return {"code": code, "has_data": False, "error": str(e)}

        if df is None or (hasattr(df, 'empty') and df.empty):
            return {"code": code, "has_data": False}

        logger.info(f"K线列名 {code}: {list(df.columns)}")

        # 自动识别列名（兼容东方财富中文列名和新浪英文列名）
        def _find_col(keywords):
            for kw in keywords:
                for c in df.columns:
                    if kw in str(c).lower():
                        return c
            return None

        date_col = _find_col(["日期", "date"])
        if date_col is None:
            date_col = df.columns[0]

        open_col = _find_col(["开盘", "open"])
        close_col = _find_col(["收盘", "close"])
        high_col = _find_col(["最高", "high"])
        low_col = _find_col(["最低", "low"])
        vol_col = _find_col(["成交量", "volume"])
        amt_col = _find_col(["成交额", "amount"])
        change_col = _find_col(["涨跌幅"])
        turnover_col = _find_col(["换手率", "turnover"])

        df = df.tail(limit)

        # 新浪的 turnover 是小数形式（0.0025 = 0.25%），需要乘100转为百分比
        is_sina_turnover = turnover_col and turnover_col == "turnover"

        kline_data = []
        for _, row in df.iterrows():
            # 换手率：新浪是小数，需先乘100再取整
            tr = None
            if turnover_col:
                raw_val = row.get(turnover_col)
                if raw_val is not None and str(raw_val) not in ("--", "nan"):
                    try:
                        import pandas as pd
                        if isinstance(raw_val, float) and pd.isna(raw_val):
                            tr = None
                        else:
                            val = float(raw_val)
                            if is_sina_turnover and val < 1:
                                tr = round(val * 100, 2)
                            else:
                                tr = round(val, 2)
                    except (ValueError, TypeError):
                        tr = None
            item = {
                "date": str(row.get(date_col, ""))[:10] if date_col else "",
                "open": self._safe_float(row.get(open_col)) if open_col else None,
                "close": self._safe_float(row.get(close_col)) if close_col else None,
                "high": self._safe_float(row.get(high_col)) if high_col else None,
                "low": self._safe_float(row.get(low_col)) if low_col else None,
                "volume": self._safe_float(row.get(vol_col)) if vol_col else None,
                "amount": self._safe_float(row.get(amt_col)) if amt_col else None,
                "change_pct": self._safe_float(row.get(change_col)) if change_col else None,
                "turnover_rate": tr,
            }
            kline_data.append(item)

        name = ""
        async with async_session() as session:
            stock = (await session.execute(
                select(DailyStock).where(DailyStock.code == code).limit(1)
            )).scalar_one_or_none()
            if stock:
                name = stock.name or ""

        return {
            "code": code,
            "name": name,
            "period": period,
            "has_data": True,
            "count": len(kline_data),
            "kline": kline_data,
        }

    @staticmethod
    def _safe_float(val) -> Optional[float]:
        if val is None or val == "--" or val == "nan":
            return None
        try:
            import pandas as pd
            if isinstance(val, float) and pd.isna(val):
                return None
            return round(float(val), 2)
        except (ValueError, TypeError):
            return None

    @staticmethod
    def _safe_int(val) -> Optional[int]:
        if val is None or val == "--" or val == "nan":
            return None
        try:
            import pandas as pd
            if isinstance(val, float) and pd.isna(val):
                return None
            return int(float(val))
        except (ValueError, TypeError):
            return None

    async def get_intraday_changes(self) -> dict:
        import akshare as ak
        import asyncio
        import os
        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        try:
            df = await asyncio.to_thread(ak.stock_changes_em)
        except Exception as e:
            logger.warning(f"获取盘中异动失败: {e}")
            return {"has_data": False, "error": str(e)}

        if df is None or df.empty:
            return {"has_data": False}

        cols = list(df.columns)
        logger.info(f"盘中异动列名: {cols}")

        # stock_changes_em 返回: 时间, 代码, 名称, 板块, 相关信息
        # 相关信息格式: 成交量(股),最新价(元),涨跌幅(小数),成交额(元)
        col_code = "代码" if "代码" in cols else None
        col_name = "名称" if "名称" in cols else None
        col_type = "板块" if "板块" in cols else None
        col_time = "时间" if "时间" in cols else None
        col_info = "相关信息" if "相关信息" in cols else None

        # 收集所有异动类型用于下拉框
        change_types = []
        if col_type:
            change_types = sorted(df[col_type].unique().tolist())

        # 从数据库获取行业信息
        code_industry_map = {}
        async with async_session() as session:
            # 取最近一个有数据的日期
            latest = (await session.execute(
                select(DailyStock.trade_date).order_by(DailyStock.trade_date.desc()).limit(1)
            )).scalar_one_or_none()
            if latest:
                stocks = (await session.execute(
                    select(DailyStock.code, DailyStock.industry, DailyStock.turnover_rate)
                    .where(DailyStock.trade_date == latest)
                )).all()
                for s in stocks:
                    code_industry_map[s.code] = {
                        "industry": s.industry or "",
                        "turnover_rate": s.turnover_rate,
                    }

        items = []
        for _, row in df.iterrows():
            try:
                code = str(row.get(col_code, ""))[:6] if col_code else ""
                if not code:
                    continue

                name = str(row.get(col_name, "")) if col_name else ""
                change_type = str(row.get(col_type, "")) if col_type else ""
                time_val = str(row.get(col_time, "")) if col_time else ""

                # 解析相关信息: 成交量,最新价,涨跌幅(小数),成交额
                close_price = None
                change_pct = None
                amount = None
                volume = None
                if col_info:
                    info = str(row.get(col_info, ""))
                    parts = info.split(",")
                    if len(parts) >= 4:
                        try:
                            volume = self._safe_float(parts[0])
                            close_price = self._safe_float(parts[1])
                            change_pct = round(self._safe_float(parts[2]) * 100, 2) if self._safe_float(parts[2]) is not None else None
                            amount = round(self._safe_float(parts[3]) / 1e8, 2) if self._safe_float(parts[3]) is not None else None
                        except (ValueError, IndexError):
                            pass

                # 从数据库补充行业和换手率
                db_info = code_industry_map.get(code, {})
                industry = db_info.get("industry", "")
                turnover_rate = db_info.get("turnover_rate")

                items.append({
                    "code": code,
                    "name": name,
                    "close_price": close_price,
                    "change_pct": change_pct,
                    "amount": amount,
                    "volume": volume,
                    "turnover_rate": turnover_rate,
                    "change_type": change_type,
                    "time": time_val,
                    "industry": industry,
                })
            except Exception:
                pass

        return {
            "has_data": True,
            "count": len(items),
            "list": items,
            "change_types": change_types,
        }

    async def get_previous_limit_up(self, date: str) -> dict:
        import akshare as ak
        import asyncio
        import os
        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        ak_date = date.replace("-", "")
        try:
            df = await asyncio.to_thread(ak.stock_zt_pool_previous_em, date=ak_date)
        except Exception as e:
            logger.warning(f"获取昨日涨停股池失败: {e}")
            return {"date": date, "has_data": False, "error": str(e)}

        if df is None or df.empty:
            return {"date": date, "has_data": False}

        cols = list(df.columns)
        logger.info(f"昨日涨停列名: {cols}")

        def _find_col(keywords):
            for kw in keywords:
                for c in cols:
                    if kw in str(c):
                        return c
            return None

        col_code = _find_col(["代码"])
        col_name = _find_col(["名称"])
        col_change = _find_col(["涨跌幅"])
        col_price = _find_col(["最新价", "现价"])
        col_days = _find_col(["连板数", "连板"])
        col_industry = _find_col(["所属行业", "行业"])

        items = []
        total_change = 0
        up_count = 0
        for _, row in df.iterrows():
            try:
                code = str(row.get(col_code, ""))[:6] if col_code else ""
                if not code:
                    continue
                change = self._safe_float(row.get(col_change)) if col_change else None
                if change is not None:
                    total_change += change
                    if change > 0:
                        up_count += 1
                items.append({
                    "code": code,
                    "name": str(row.get(col_name, "")) if col_name else "",
                    "change_pct": change,
                    "close_price": self._safe_float(row.get(col_price)) if col_price else None,
                    "consecutive_days": self._safe_int(row.get(col_days)) if col_days else None,
                    "industry": str(row.get(col_industry, "")) if col_industry else "",
                })
            except Exception:
                pass

        avg_change = round(total_change / len(items), 2) if items else 0
        up_ratio = round(up_count / len(items) * 100, 2) if items else 0

        return {
            "date": date,
            "has_data": True,
            "count": len(items),
            "avg_change": avg_change,
            "up_ratio": up_ratio,
            "up_count": up_count,
            "list": items,
        }

    async def get_dragon_tiger_statistic(self, symbol: str) -> dict:
        import akshare as ak
        import asyncio
        import os
        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        try:
            df = await asyncio.to_thread(ak.stock_lhb_stock_statistic_em, symbol=symbol)
        except Exception as e:
            logger.warning(f"获取龙虎榜统计失败 {symbol}: {e}")
            return {"code": symbol, "has_data": False, "error": str(e)}

        if df is None or df.empty:
            return {"code": symbol, "has_data": False}

        cols = list(df.columns)
        logger.info(f"龙虎榜统计列名: {cols}")

        def _find_col(keywords):
            for kw in keywords:
                for c in cols:
                    if kw in str(c):
                        return c
            return None

        col_date = _find_col(["日期", "上榜日"])
        col_reason = _find_col(["上榜原因", "原因"])
        col_buy = _find_col(["买入额", "龙虎榜买入额", "买入"])
        col_sell = _find_col(["卖出额", "龙虎榜卖出额", "卖出"])
        col_net = _find_col(["净买额", "龙虎榜净买额", "净买入", "净买"])

        items = []
        for _, row in df.iterrows():
            try:
                items.append({
                    "date": str(row.get(col_date, ""))[:10] if col_date else "",
                    "reason": str(row.get(col_reason, "")) if col_reason else "",
                    "buy_amount": self._safe_float(row.get(col_buy)) if col_buy else None,
                    "sell_amount": self._safe_float(row.get(col_sell)) if col_sell else None,
                    "net_buy": self._safe_float(row.get(col_net)) if col_net else None,
                })
            except Exception:
                pass

        return {"code": symbol, "has_data": True, "count": len(items), "list": items}

    async def get_individual_fund_flow(self, code: str) -> dict:
        import akshare as ak
        import asyncio
        import os
        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        try:
            df = await asyncio.to_thread(ak.stock_individual_fund_flow, stock=code, market="sh" if code.startswith("6") else "sz")
        except Exception as e:
            logger.warning(f"获取个股资金流向失败 {code}: {e}")
            try:
                df = await asyncio.to_thread(ak.stock_individual_fund_flow, stock=code, market="sz")
            except Exception as e2:
                return {"code": code, "has_data": False, "error": str(e2)}

        if df is None or df.empty:
            return {"code": code, "has_data": False}

        logger.info(f"个股资金流向列名: {list(df.columns)}")

        items = []
        for _, row in df.tail(30).iterrows():
            try:
                date_val = None
                for col in df.columns:
                    if "日期" in str(col) or "date" in str(col).lower():
                        date_val = str(row.get(col, ""))[:10]
                        break

                main_net = None
                for col in df.columns:
                    if "主力净流入" in str(col) or "净流入-净额" in str(col):
                        main_net = self._safe_float(row.get(col))
                        break

                super_net = None
                for col in df.columns:
                    if "超大单" in str(col) and "净流入" in str(col):
                        super_net = self._safe_float(row.get(col))
                        break

                big_net = None
                for col in df.columns:
                    if "大单" in str(col) and "净流入" in str(col) and "超大" not in str(col):
                        big_net = self._safe_float(row.get(col))
                        break

                mid_net = None
                for col in df.columns:
                    if "中单" in str(col) and "净流入" in str(col):
                        mid_net = self._safe_float(row.get(col))
                        break

                small_net = None
                for col in df.columns:
                    if "小单" in str(col) and "净流入" in str(col):
                        small_net = self._safe_float(row.get(col))
                        break

                items.append({
                    "date": date_val,
                    "main_net_inflow": main_net,
                    "super_large_net": super_net,
                    "large_net": big_net,
                    "medium_net": mid_net,
                    "small_net": small_net,
                })
            except Exception:
                pass

        return {"code": code, "has_data": True, "count": len(items), "list": items}

    async def get_stock_diagnosis(self, code: str) -> dict:
        import akshare as ak
        import asyncio
        import os
        os.environ.pop("http_proxy", None)
        os.environ.pop("https_proxy", None)
        os.environ["NO_PROXY"] = "*"

        info = {}
        name = ""

        # 1. 优先尝试东方财富个股信息接口
        try:
            df = await asyncio.to_thread(ak.stock_individual_info_em, symbol=code)
            if df is not None and not df.empty:
                cols = list(df.columns)
                item_col = None
                val_col = None
                for c in cols:
                    if "item" in str(c).lower() or "项目" in str(c):
                        item_col = c
                    if "value" in str(c).lower() or "值" in str(c):
                        val_col = c
                if item_col is None and len(cols) >= 2:
                    item_col = cols[0]
                if val_col is None and len(cols) >= 2:
                    val_col = cols[1]
                if item_col and val_col:
                    for _, row in df.iterrows():
                        key = str(row.get(item_col, ""))
                        val = str(row.get(val_col, ""))
                        info[key] = val
        except Exception as e:
            logger.warning(f"东方财富个股信息接口不可用 {code}: {e}")

        # 2. 从数据库获取行情数据
        stock_data = None
        async with async_session() as session:
            stock = (await session.execute(
                select(DailyStock).where(DailyStock.code == code).limit(1)
            )).scalar_one_or_none()
            if stock:
                stock_data = stock
                if not name:
                    name = stock.name or ""

        # 3. 如果东方财富接口失败，从数据库构建行情信息
        if not info:
            if stock_data:
                info["股票简称"] = stock_data.name or ""
                name = stock_data.name or ""
                info["最新价"] = str(stock_data.close_price) if stock_data.close_price else ""
                info["涨跌幅"] = f"{stock_data.close_change}%" if stock_data.close_change is not None else ""
                info["今开"] = str(stock_data.open_price) if stock_data.open_price else ""
                info["最高"] = str(stock_data.high_price) if stock_data.high_price else ""
                info["最低"] = str(stock_data.low_price) if stock_data.low_price else ""
                info["昨收"] = str(stock_data.pre_close) if stock_data.pre_close else ""
                info["成交量(万手)"] = str(round(stock_data.volume or 0, 2))
                info["成交额(亿)"] = str(round(stock_data.amount or 0, 2))
                info["振幅"] = f"{stock_data.amplitude}%" if stock_data.amplitude is not None else ""
                info["换手率"] = f"{stock_data.turnover_rate}%" if stock_data.turnover_rate is not None else ""
                info["流通市值(亿)"] = str(round(stock_data.float_mv or 0, 2))
                info["总市值(亿)"] = str(round(stock_data.total_mv or 0, 2))

        # 4. 无论东方财富是否成功，都用巨潮信息补充公司基本面（行业、主营业务等）
        if not info.get("所属行业") and not info.get("主营业务"):
            try:
                profile_df = await asyncio.to_thread(ak.stock_profile_cninfo, symbol=code)
                if profile_df is not None and not profile_df.empty:
                    row = profile_df.iloc[0]
                    if not name:
                        name = str(row.get("A股简称", ""))
                    # 只补充 info 中没有的字段
                    for col in profile_df.columns:
                        val = str(row.get(col, ""))
                        if val and val != "None" and col not in info:
                            info[col] = val
            except Exception as e:
                logger.warning(f"巨潮信息接口失败 {code}: {e}")

        # 4. 从数据库获取概念和行业
        concepts = ""
        industry = ""
        if stock_data:
            concepts = stock_data.concepts or ""
            industry = stock_data.industry or ""
        else:
            async with async_session() as session:
                stock = (await session.execute(
                    select(DailyStock).where(DailyStock.code == code).limit(1)
                )).scalar_one_or_none()
                if stock:
                    concepts = stock.concepts or ""
                    industry = stock.industry or ""

        # 如果数据库中没有行业信息，用巨潮信息的所属行业补充
        if not industry:
            industry = info.get("所属行业", "")

        concept_list = [c.strip() for c in concepts.split(";") if c.strip()] if concepts else []

        pe = info.get("市盈率(动态)", info.get("市盈率-动态", None))
        pb = info.get("市净率", None)
        total_mv = info.get("总市值", info.get("总市值(亿)", None))
        float_mv = info.get("流通市值", info.get("流通市值(亿)", None))
        if not name:
            name = info.get("股票简称", info.get("公司名称", info.get("A股简称", "")))

        return {
            "code": code,
            "name": name,
            "has_data": bool(info),
            "info": info,
            "industry": industry,
            "concepts": concept_list[:20],
            "pe": pe,
            "pb": pb,
            "total_mv": total_mv,
            "float_mv": float_mv,
        }

    async def get_sector_heatmap(self, date: str) -> dict:
        async with async_session() as session:
            sectors = (await session.execute(
                select(SectorIndex).where(SectorIndex.trade_date == date)
            )).scalars().all()

            flows = (await session.execute(
                select(SectorFundFlow).where(SectorFundFlow.trade_date == date)
            )).scalars().all()

            flow_map = {}
            for f in flows:
                flow_map[f"{f.type}_{f.name}"] = {
                    "net_inflow": f.net_inflow,
                    "inflow": f.inflow,
                    "outflow": f.outflow,
                }

            industry_items = []
            concept_items = []

            for s in sectors:
                key = f"{s.type}_{s.name}"
                flow = flow_map.get(key, {})
                item = {
                    "name": s.name,
                    "change_pct": s.change_pct or 0,
                    "stock_count": s.stock_count or 0,
                    "up_count": s.up_count or 0,
                    "down_count": s.down_count or 0,
                    "net_inflow": flow.get("net_inflow"),
                }
                if s.type == "industry":
                    industry_items.append(item)
                elif s.type == "concept":
                    concept_items.append(item)

            return {
                "date": date,
                "industry": industry_items,
                "concept": concept_items,
            }


analysis_service = AnalysisService()
