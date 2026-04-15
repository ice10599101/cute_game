"""股票数据相关API路由"""
from fastapi import APIRouter, Query

from app.schemas import ResponseBase
from app.services.analysis import analysis_service

router = APIRouter(prefix="/stocks", tags=["股票数据"])


@router.get("/dates", summary="获取可用数据日期列表")
async def get_available_dates():
    dates = await analysis_service.get_available_dates()
    return ResponseBase(data=dates)


@router.get("/overview", summary="获取市场概况")
async def get_market_overview(date: str = Query(..., description="交易日期 YYYY-MM-DD")):
    data = await analysis_service.get_market_overview(date)
    if "error" in data:
        return ResponseBase(code=500, message=data["error"])
    return ResponseBase(data=data)


@router.get("/search", summary="搜索股票")
async def search_stocks(
    date: str = Query(..., description="交易日期"),
    keyword: str = Query("", description="搜索关键词"),
    sort_by: str = Query("close_change", description="排序字段"),
    sort_order: str = Query("desc", description="排序方向"),
    limit: int = Query(100, description="返回数量限制"),
):
    data = await analysis_service.search_stocks(
        date=date, keyword=keyword, sort_by=sort_by,
        sort_order=sort_order, limit=limit,
    )
    return ResponseBase(data=data)


@router.get("/limit-up", summary="获取涨停复盘分析")
async def get_limit_up_analysis(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_limit_up_analysis(date)
    return ResponseBase(data=data)


@router.get("/limit-down", summary="获取跌停分析")
async def get_limit_down_analysis(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_limit_down_analysis(date)
    return ResponseBase(data=data)


@router.get("/sectors", summary="获取板块统计")
async def get_sector_statistics(
    date: str = Query(..., description="交易日期"),
    top_n: int = Query(20, description="返回排名数量"),
):
    data = await analysis_service.get_sector_statistics(date, top_n)
    return ResponseBase(data=data)


@router.get("/capital-flow", summary="获取资金流向")
async def get_capital_flow(
    date: str = Query(..., description="交易日期"),
    top_n: int = Query(20, description="返回排名数量"),
):
    data = await analysis_service.get_capital_flow(date, top_n)
    return ResponseBase(data=data)


@router.get("/index-quotes", summary="获取大盘指数行情")
async def get_index_quotes(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_index_quotes(date)
    return ResponseBase(data=data)


@router.get("/dragon-tiger", summary="获取龙虎榜数据")
async def get_dragon_tiger(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_dragon_tiger(date)
    return ResponseBase(data=data)


@router.get("/margin-trading", summary="获取融资融券数据")
async def get_margin_trading(
    date: str = Query(..., description="交易日期"),
    top_n: int = Query(20, description="返回排名数量"),
):
    data = await analysis_service.get_margin_trading(date, top_n)
    return ResponseBase(data=data)


@router.get("/strong-pool", summary="获取强势股池数据")
async def get_strong_pool(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_strong_pool(date)
    return ResponseBase(data=data)


@router.get("/block-trade", summary="获取大宗交易数据")
async def get_block_trade(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_block_trade(date)
    return ResponseBase(data=data)


@router.get("/market-sentiment", summary="获取市场情绪指标")
async def get_market_sentiment(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_market_sentiment(date)
    return ResponseBase(data=data)


@router.get("/kline", summary="获取个股K线数据")
async def get_stock_kline(
    code: str = Query(..., description="股票代码"),
    period: str = Query("daily", description="周期: daily/weekly/monthly"),
    limit: int = Query(120, description="返回数据条数"),
):
    data = await analysis_service.get_stock_kline(code, period, limit)
    return ResponseBase(data=data)


@router.get("/intraday-changes", summary="获取盘中异动数据")
async def get_intraday_changes():
    data = await analysis_service.get_intraday_changes()
    return ResponseBase(data=data)


@router.get("/previous-limit-up", summary="获取昨日涨停股池表现")
async def get_previous_limit_up(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_previous_limit_up(date)
    return ResponseBase(data=data)


@router.get("/dragon-tiger-statistic", summary="获取龙虎榜个股统计")
async def get_dragon_tiger_statistic(symbol: str = Query(..., description="股票代码")):
    data = await analysis_service.get_dragon_tiger_statistic(symbol)
    return ResponseBase(data=data)


@router.get("/individual-fund-flow", summary="获取个股资金流向")
async def get_individual_fund_flow(code: str = Query(..., description="股票代码")):
    data = await analysis_service.get_individual_fund_flow(code)
    return ResponseBase(data=data)


@router.get("/stock-diagnosis", summary="获取个股三维体检")
async def get_stock_diagnosis(code: str = Query(..., description="股票代码")):
    data = await analysis_service.get_stock_diagnosis(code)
    return ResponseBase(data=data)


@router.get("/sector-heatmap", summary="获取板块热力图数据")
async def get_sector_heatmap(date: str = Query(..., description="交易日期")):
    data = await analysis_service.get_sector_heatmap(date)
    return ResponseBase(data=data)
