"""自选股与预警服务"""
from typing import Optional
from datetime import datetime

from loguru import logger
from sqlalchemy import select, delete

from app.database import async_session
from app.models import WatchlistItem, AlertLog, DailyStock


class WatchlistService:
    """自选股管理服务"""

    # ===== 自选股管理 =====
    async def add_stock(self, code: str, name: str = "",
                        alert_price_up: Optional[float] = None,
                        alert_price_down: Optional[float] = None,
                        alert_change_up: Optional[float] = None,
                        alert_change_down: Optional[float] = None,
                        notes: Optional[str] = None) -> dict:
        """添加自选股"""
        async with async_session() as session:
            # 检查是否已存在
            stmt = select(WatchlistItem).where(WatchlistItem.code == code)
            result = await session.execute(stmt)
            if result.scalar_one_or_none():
                return {"error": f"股票 {code} 已在自选列表中"}

            item = WatchlistItem(
                code=code,
                name=name,
                alert_price_up=alert_price_up,
                alert_price_down=alert_price_down,
                alert_change_up=alert_change_up,
                alert_change_down=alert_change_down,
                notes=notes,
            )
            session.add(item)
            await session.commit()

        return {"message": f"已添加 {code} {name}", "code": code, "name": name}

    async def remove_stock(self, code: str) -> dict:
        """删除自选股"""
        async with async_session() as session:
            stmt = delete(WatchlistItem).where(WatchlistItem.code == code)
            result = await session.execute(stmt)
            await session.commit()

            if result.rowcount > 0:
                return {"message": f"已删除 {code}"}
            return {"error": f"未找到股票 {code}"}

    async def update_stock(self, code: str, **kwargs) -> dict:
        """更新自选股信息"""
        async with async_session() as session:
            stmt = select(WatchlistItem).where(WatchlistItem.code == code)
            result = await session.execute(stmt)
            item = result.scalar_one_or_none()

            if not item:
                return {"error": f"未找到股票 {code}"}

            for key, val in kwargs.items():
                if val is not None and hasattr(item, key):
                    setattr(item, key, val)

            await session.commit()

        return {"message": f"已更新 {code}"}

    async def list_stocks(self, date: str = None) -> list:
        """列出所有自选股，并关联最新行情数据"""
        async with async_session() as session:
            stmt = select(WatchlistItem).order_by(WatchlistItem.created_at.desc())
            result = await session.execute(stmt)
            items = result.scalars().all()

            if not items:
                return []

            codes = [item.code for item in items]

            # 查询 DailyStock 行情数据
            stock_info = {}
            if date:
                stmt2 = select(DailyStock).where(
                    DailyStock.trade_date == date,
                    DailyStock.code.in_(codes),
                )
            else:
                # 查询每个股票最新日期的行情
                from sqlalchemy import func as sa_func, or_
                latest_date_stmt = (
                    select(DailyStock.code, sa_func.max(DailyStock.trade_date).label("latest_date"))
                    .where(DailyStock.code.in_(codes))
                    .group_by(DailyStock.code)
                )
                date_result = await session.execute(latest_date_stmt)
                date_map = {row.code: row.latest_date for row in date_result.all()}

                if date_map:
                    conditions = [
                        (DailyStock.code == code) & (DailyStock.trade_date == d)
                        for code, d in date_map.items()
                    ]
                    stmt2 = select(DailyStock).where(or_(*conditions))
                else:
                    stmt2 = None

            if stmt2 is not None:
                result2 = await session.execute(stmt2)
                for stock in result2.scalars().all():
                    stock_info[stock.code] = stock

            result_list = []
            for item in items:
                stock = stock_info.get(item.code)
                row = {
                    "id": item.id,
                    "code": item.code,
                    "name": item.name or (stock.name if stock else None),
                    "alert_price_up": item.alert_price_up,
                    "alert_price_down": item.alert_price_down,
                    "alert_change_up": item.alert_change_up,
                    "alert_change_down": item.alert_change_down,
                    "notes": item.notes,
                    "created_at": str(item.created_at),
                }
                # 附加行情数据
                if stock:
                    row.update({
                        "trade_date": stock.trade_date,
                        "close_price": stock.close_price,
                        "pre_close": stock.pre_close,
                        "open_price": stock.open_price,
                        "high_price": stock.high_price,
                        "low_price": stock.low_price,
                        "close_change": stock.close_change,
                        "open_change": stock.open_change,
                        "high_change": stock.high_change,
                        "low_change": stock.low_change,
                        "amount": stock.amount,
                        "volume": stock.volume,
                        "max_gain": stock.max_gain,
                        "max_loss": stock.max_loss,
                    })
                result_list.append(row)

            return result_list

    # ===== 预警检查 =====
    async def check_alerts(self, date: str) -> list:
        """检查预警条件"""
        alerts_triggered = []

        async with async_session() as session:
            # 获取所有自选股
            stmt = select(WatchlistItem)
            result = await session.execute(stmt)
            watchlist = result.scalars().all()

            if not watchlist:
                return []

            # 获取当日行情
            for item in watchlist:
                stmt2 = select(DailyStock).where(
                    DailyStock.trade_date == date,
                    DailyStock.code == item.code,
                )
                result2 = await session.execute(stmt2)
                stock = result2.scalar_one_or_none()

                if not stock:
                    continue

                price = stock.close_price
                change = stock.close_change or 0

                # 价格上破预警
                if item.alert_price_up and price and price >= item.alert_price_up:
                    alert = AlertLog(
                        code=item.code,
                        name=item.name or stock.name,
                        alert_type="price_up",
                        alert_value=item.alert_price_up,
                        current_value=price,
                        trade_date=date,
                    )
                    session.add(alert)
                    alerts_triggered.append({
                        "code": item.code,
                        "name": item.name or stock.name,
                        "alert_type": "价格上涨预警",
                        "condition": f"价格>={item.alert_price_up}",
                        "current_price": price,
                        "current_change": change,
                    })

                # 价格下破预警
                if item.alert_price_down and price and price <= item.alert_price_down:
                    alert = AlertLog(
                        code=item.code,
                        name=item.name or stock.name,
                        alert_type="price_down",
                        alert_value=item.alert_price_down,
                        current_value=price,
                        trade_date=date,
                    )
                    session.add(alert)
                    alerts_triggered.append({
                        "code": item.code,
                        "name": item.name or stock.name,
                        "alert_type": "价格下跌预警",
                        "condition": f"价格<={item.alert_price_down}",
                        "current_price": price,
                        "current_change": change,
                    })

                # 涨幅上破预警
                if item.alert_change_up and change >= item.alert_change_up:
                    alert = AlertLog(
                        code=item.code,
                        name=item.name or stock.name,
                        alert_type="change_up",
                        alert_value=item.alert_change_up,
                        current_value=change,
                        trade_date=date,
                    )
                    session.add(alert)
                    alerts_triggered.append({
                        "code": item.code,
                        "name": item.name or stock.name,
                        "alert_type": "涨幅预警",
                        "condition": f"涨幅>={item.alert_change_up}%",
                        "current_change": change,
                    })

                # 跌幅下破预警
                if item.alert_change_down and change <= -item.alert_change_down:
                    alert = AlertLog(
                        code=item.code,
                        name=item.name or stock.name,
                        alert_type="change_down",
                        alert_value=-item.alert_change_down,
                        current_value=change,
                        trade_date=date,
                    )
                    session.add(alert)
                    alerts_triggered.append({
                        "code": item.code,
                        "name": item.name or stock.name,
                        "alert_type": "跌幅预警",
                        "condition": f"跌幅>={item.alert_change_down}%",
                        "current_change": change,
                    })

            await session.commit()

        return alerts_triggered

    async def get_alert_logs(self, limit: int = 50) -> list:
        """获取预警日志"""
        async with async_session() as session:
            stmt = select(AlertLog).order_by(AlertLog.created_at.desc()).limit(limit)
            result = await session.execute(stmt)
            logs = result.scalars().all()

            return [
                {
                    "id": log.id,
                    "code": log.code,
                    "name": log.name,
                    "alert_type": log.alert_type,
                    "alert_value": log.alert_value,
                    "current_value": log.current_value,
                    "trade_date": log.trade_date,
                    "is_sent": log.is_sent,
                    "created_at": str(log.created_at),
                }
                for log in logs
            ]


# 全局单例
watchlist_service = WatchlistService()
