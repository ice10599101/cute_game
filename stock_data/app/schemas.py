"""Pydantic数据模型（请求/响应）"""
from typing import Optional, List, Union
from pydantic import BaseModel


# ============ 通用 ============
class ResponseBase(BaseModel):
    code: int = 200
    message: str = "success"
    data: Optional[Union[dict, list]] = None


class PageRequest(BaseModel):
    page: int = 1
    page_size: int = 70


class DateRequest(BaseModel):
    date: str  # YYYY-MM-DD


class DateRangeRequest(BaseModel):
    start_date: str
    end_date: str


# ============ 股票数据 ============
class DailyStockItem(BaseModel):
    trade_date: str
    code: str
    name: str
    pre_close: Optional[float] = None
    open_price: Optional[float] = None
    close_price: Optional[float] = None
    high_price: Optional[float] = None
    low_price: Optional[float] = None
    open_change: Optional[float] = None
    close_change: Optional[float] = None
    high_change: Optional[float] = None
    low_change: Optional[float] = None
    ma5: Optional[float] = None
    ma10: Optional[float] = None
    ma20: Optional[float] = None
    volume: Optional[float] = None
    amount: Optional[float] = None
    float_mv: Optional[float] = None
    total_mv: Optional[float] = None
    turnover_rate: Optional[float] = None
    amplitude: Optional[float] = None
    max_gain: Optional[float] = None
    max_loss: Optional[float] = None
    industry: Optional[str] = None
    concepts: Optional[str] = None
    popularity: Optional[int] = None
    auction_volume: Optional[float] = None


class StockQueryRequest(BaseModel):
    query: str
    page: int = 1


class StockSearchRequest(BaseModel):
    keyword: str
    date: Optional[str] = None


# ============ 涨停/跌停 ============
class LimitUpItem(BaseModel):
    trade_date: str
    code: str
    name: str
    close_change: Optional[float] = None
    first_time: Optional[str] = None
    last_time: Optional[str] = None
    open_count: Optional[int] = None
    consecutive_days: Optional[int] = None
    board_info: Optional[str] = None
    reason: Optional[str] = None
    limit_type: Optional[str] = None
    seal_amount: Optional[float] = None
    seal_vol_ratio: Optional[float] = None
    seal_float_ratio: Optional[float] = None
    industry: Optional[str] = None
    concepts: Optional[str] = None


# ============ 自选股 ============
class WatchlistAddRequest(BaseModel):
    code: str
    name: Optional[str] = ""
    alert_price_up: Optional[float] = None
    alert_price_down: Optional[float] = None
    alert_change_up: Optional[float] = None
    alert_change_down: Optional[float] = None
    notes: Optional[str] = None


class WatchlistUpdateRequest(BaseModel):
    code: str
    name: Optional[str] = None
    alert_price_up: Optional[float] = None
    alert_price_down: Optional[float] = None
    alert_change_up: Optional[float] = None
    alert_change_down: Optional[float] = None
    notes: Optional[str] = None


class WatchlistItemResponse(BaseModel):
    id: int
    code: str
    name: str
    alert_price_up: Optional[float] = None
    alert_price_down: Optional[float] = None
    alert_change_up: Optional[float] = None
    alert_change_down: Optional[float] = None
    notes: Optional[str] = None
    created_at: Optional[str] = None


# ============ 报告 ============
class ReportGenerateRequest(BaseModel):
    date: str
    format: str = "markdown"  # markdown / html


class ReportItem(BaseModel):
    trade_date: str
    title: Optional[str] = None
    up_count: Optional[int] = None
    down_count: Optional[int] = None
    limit_up_count: Optional[int] = None
    limit_down_count: Optional[int] = None
    avg_change: Optional[float] = None
    created_at: Optional[str] = None


# ============ Cookie管理（已废弃，AKShare无需Cookie） ============
class CookieSaveRequest(BaseModel):
    cookie: str = ""
    hexin_v: Optional[str] = ""


class CookieInfoResponse(BaseModel):
    has_cookie: bool = False
    has_hexin_v: bool = False
    cookie_preview: Optional[str] = None
    hexin_v_preview: Optional[str] = None


# ============ 板块统计 ============
class SectorStatItem(BaseModel):
    name: str
    avg_change: float
    stock_count: int
    type: str  # industry / concept


class CapitalFlowItem(BaseModel):
    name: str
    type: str  # industry / concept
    inflow: float
    outflow: float
    net_inflow: float
    stock_count: int


# ============ 市场概况 ============
class MarketOverview(BaseModel):
    total: int
    up_count: int
    down_count: int
    flat_count: int
    limit_up_count: int
    limit_down_count: int
    up_ratio: float
    avg_change: float


# ============ 数据下载 ============
class DownloadRequest(BaseModel):
    date: str
    data_type: str = "stock"  # stock / index / bond / kline / yd_jygs
    overwrite: bool = False


class DownloadProgress(BaseModel):
    task_id: str
    status: str  # running / completed / failed
    progress: float
    message: str
