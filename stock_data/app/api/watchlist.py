"""自选股与预警相关API路由"""
from fastapi import APIRouter, Query

from app.schemas import (
    ResponseBase,
    WatchlistAddRequest,
    WatchlistUpdateRequest,
)
from app.services.watchlist_service import watchlist_service

router = APIRouter(prefix="/watchlist", tags=["自选股"])


@router.get("/list", summary="获取自选股列表")
async def list_watchlist(date: str = Query(None, description="交易日期，不传则取最新")):
    """获取所有自选股及其预警配置和行情数据"""
    data = await watchlist_service.list_stocks(date=date)
    return ResponseBase(data=data)


@router.post("/add", summary="添加自选股")
async def add_watchlist(request: WatchlistAddRequest):
    """
    添加一只股票到自选列表。
    可同时设置价格预警和涨幅预警条件。
    """
    data = await watchlist_service.add_stock(
        code=request.code,
        name=request.name,
        alert_price_up=request.alert_price_up,
        alert_price_down=request.alert_price_down,
        alert_change_up=request.alert_change_up,
        alert_change_down=request.alert_change_down,
        notes=request.notes,
    )
    if "error" in data:
        return ResponseBase(code=500, message=data["error"])
    return ResponseBase(data=data)


@router.put("/update", summary="更新自选股信息")
async def update_watchlist(request: WatchlistUpdateRequest):
    """更新自选股的预警条件和备注"""
    update_fields = request.model_dump(exclude={"code"}, exclude_none=True)
    data = await watchlist_service.update_stock(code=request.code, **update_fields)
    if "error" in data:
        return ResponseBase(code=500, message=data["error"])
    return ResponseBase(data=data)


@router.delete("/remove", summary="删除自选股")
async def remove_watchlist(code: str = Query(..., description="股票代码")):
    data = await watchlist_service.remove_stock(code)
    if "error" in data:
        return ResponseBase(code=500, message=data["error"])
    return ResponseBase(data=data)


@router.get("/alerts/check", summary="检查预警")
async def check_alerts(date: str = Query(..., description="交易日期")):
    """
    检查所有自选股的预警条件是否触发。
    比对当日行情与预设的预警阈值。
    """
    data = await watchlist_service.check_alerts(date)
    return ResponseBase(data=data)


@router.get("/alerts/logs", summary="获取预警日志")
async def get_alert_logs(limit: int = Query(50, description="返回数量")):
    """获取历史预警触发记录"""
    data = await watchlist_service.get_alert_logs(limit)
    return ResponseBase(data=data)
