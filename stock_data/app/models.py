"""ORM模型定义"""
from sqlalchemy import Column, String, Float, Integer, DateTime, Text, Boolean, Index
from sqlalchemy.sql import func
from app.database import Base


class DailyStock(Base):
    """每日股票行情数据"""
    __tablename__ = "daily_stock"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    pre_close = Column(Float)
    open_price = Column(Float)
    close_price = Column(Float)
    high_price = Column(Float)
    low_price = Column(Float)
    open_change = Column(Float)
    close_change = Column(Float)
    high_change = Column(Float)
    low_change = Column(Float)
    ma5 = Column(Float)
    ma10 = Column(Float)
    ma20 = Column(Float)
    volume = Column(Float)
    amount = Column(Float)
    float_mv = Column(Float)
    total_mv = Column(Float)
    turnover_rate = Column(Float)
    amplitude = Column(Float)
    max_gain = Column(Float)
    max_loss = Column(Float)
    industry = Column(String(100))
    concepts = Column(Text)
    popularity = Column(Integer)
    auction_volume = Column(Float)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_date_code", "trade_date", "code", unique=True),
    )


class LimitUpRecord(Base):
    """涨停记录"""
    __tablename__ = "limit_up_record"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    close_change = Column(Float)
    latest_price = Column(Float)
    amount = Column(Float)
    float_mv = Column(Float)
    turnover_rate = Column(Float)
    first_time = Column(String(20))
    last_time = Column(String(20))
    open_count = Column(Integer, default=0)
    consecutive_days = Column(Integer, default=1)
    board_info = Column(String(20))
    limit_type = Column(String(50))
    seal_amount = Column(Float)
    industry = Column(String(100))
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_zt_date_code", "trade_date", "code", unique=True),
    )


class LimitDownRecord(Base):
    """跌停记录"""
    __tablename__ = "limit_down_record"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    close_change = Column(Float)
    first_time = Column(String(20))
    last_time = Column(String(20))
    consecutive_days = Column(Integer, default=1)
    board_info = Column(String(20))
    reason = Column(String(500))
    industry = Column(String(100))
    concepts = Column(Text)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_dt_date_code", "trade_date", "code", unique=True),
    )


class BrokenBoardRecord(Base):
    """炸板记录"""
    __tablename__ = "broken_board_record"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    close_change = Column(Float)
    limit_price = Column(Float)
    amount = Column(Float)
    turnover_rate = Column(Float)
    amplitude = Column(Float)
    open_count = Column(Integer, default=0)
    first_time = Column(String(20))
    last_time = Column(String(20))
    board_info = Column(String(20))
    industry = Column(String(100))
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_zb_date_code", "trade_date", "code", unique=True),
    )


class IndexDaily(Base):
    """指数日线数据"""
    __tablename__ = "index_daily"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(10), nullable=False)
    name = Column(String(20))
    open_price = Column(Float)
    close_price = Column(Float)
    high_price = Column(Float)
    low_price = Column(Float)
    change_pct = Column(Float)
    turnover_rate = Column(Float)
    amount = Column(Float)
    volume = Column(Float)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_index_date_code", "trade_date", "code", unique=True),
    )


class SectorIndex(Base):
    """行业/概念指数数据"""
    __tablename__ = "sector_index"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(10), nullable=False)
    name = Column(String(50))
    change_pct = Column(Float)
    type = Column(String(20))
    stock_count = Column(Integer)
    up_count = Column(Integer)
    down_count = Column(Integer)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_sector_date_code", "trade_date", "code", unique=True),
    )


class SectorFundFlow(Base):
    """板块资金流向数据"""
    __tablename__ = "sector_fund_flow"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    name = Column(String(50), nullable=False)
    type = Column(String(20), nullable=False)
    inflow = Column(Float)
    outflow = Column(Float)
    net_inflow = Column(Float)
    stock_count = Column(Integer)
    change_pct = Column(Float)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_fund_date_name", "trade_date", "name", "type", unique=True),
    )


class DragonTigerRecord(Base):
    """龙虎榜数据"""
    __tablename__ = "dragon_tiger_record"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    close_change = Column(Float)
    reason = Column(String(100))
    buy_amount = Column(Float)
    sell_amount = Column(Float)
    net_buy = Column(Float)
    buy_seats = Column(Text)
    sell_seats = Column(Text)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_lhb_date_code", "trade_date", "code", unique=True),
    )


class MarginTrading(Base):
    """融资融券数据"""
    __tablename__ = "margin_trading"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    rz_buy = Column(Float)
    rq_sell = Column(Float)
    rz_balance = Column(Float)
    rq_balance = Column(Float)
    rzrq_balance = Column(Float)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_margin_date_code", "trade_date", "code", unique=True),
    )


class StrongStockPool(Base):
    """强势股池数据"""
    __tablename__ = "strong_stock_pool"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    close_change = Column(Float)
    latest_price = Column(Float)
    amount = Column(Float)
    turnover_rate = Column(Float)
    amplitude = Column(Float)
    consecutive_up_days = Column(Integer)
    pool_type = Column(String(50))
    industry = Column(String(100))
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_strong_date_code", "trade_date", "code", unique=True),
    )


class BlockTrade(Base):
    """大宗交易数据"""
    __tablename__ = "block_trade"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, index=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    trade_price = Column(Float)
    close_price = Column(Float)
    premium_rate = Column(Float)
    trade_volume = Column(Float)
    trade_amount = Column(Float)
    buyer = Column(String(100))
    seller = Column(String(100))
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_block_date_code", "trade_date", "code", unique=True),
    )


class WatchlistItem(Base):
    """自选股"""
    __tablename__ = "watchlist"

    id = Column(Integer, primary_key=True, autoincrement=True)
    code = Column(String(6), nullable=False, unique=True, index=True)
    name = Column(String(20))
    alert_price_up = Column(Float, nullable=True)
    alert_price_down = Column(Float, nullable=True)
    alert_change_up = Column(Float, nullable=True)
    alert_change_down = Column(Float, nullable=True)
    notes = Column(String(500), nullable=True)
    created_at = Column(DateTime, server_default=func.now())


class AlertLog(Base):
    """预警日志"""
    __tablename__ = "alert_log"

    id = Column(Integer, primary_key=True, autoincrement=True)
    code = Column(String(6), nullable=False, index=True)
    name = Column(String(20))
    alert_type = Column(String(50))
    alert_value = Column(Float)
    current_value = Column(Float)
    trade_date = Column(String(10))
    is_sent = Column(Boolean, default=False)
    created_at = Column(DateTime, server_default=func.now())


class DailyReport(Base):
    """每日报告"""
    __tablename__ = "daily_report"

    id = Column(Integer, primary_key=True, autoincrement=True)
    trade_date = Column(String(10), nullable=False, unique=True, index=True)
    title = Column(String(200))
    content_md = Column(Text)
    content_html = Column(Text)
    up_count = Column(Integer)
    down_count = Column(Integer)
    limit_up_count = Column(Integer)
    limit_down_count = Column(Integer)
    avg_change = Column(Float)
    created_at = Column(DateTime, server_default=func.now())


class StockKline(Base):
    """个股K线缓存数据"""
    __tablename__ = "stock_kline"

    id = Column(Integer, primary_key=True, autoincrement=True)
    code = Column(String(6), nullable=False, index=True)
    trade_date = Column(String(10), nullable=False, index=True)
    period = Column(String(10), nullable=False, default="daily")
    open_price = Column(Float)
    close_price = Column(Float)
    high_price = Column(Float)
    low_price = Column(Float)
    volume = Column(Float)
    amount = Column(Float)
    turnover_rate = Column(Float)
    change_pct = Column(Float)
    created_at = Column(DateTime, server_default=func.now())

    __table_args__ = (
        Index("idx_kline_code_date_period", "code", "trade_date", "period", unique=True),
    )
