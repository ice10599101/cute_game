"""报告相关API路由"""
from fastapi import APIRouter, Query

from app.schemas import ResponseBase, ReportGenerateRequest
from app.services.report_generator import report_generator

router = APIRouter(prefix="/reports", tags=["报告"])


@router.post("/generate", summary="生成每日复盘报告")
async def generate_report(request: ReportGenerateRequest):
    """
    根据指定日期的数据生成每日复盘报告。
    报告包含：市场概况、涨停复盘、热门板块、资金流向。
    """
    data = await report_generator.generate_report(request.date)
    if "error" in data:
        return ResponseBase(code=500, message=data["error"])
    return ResponseBase(data=data)


@router.get("/list", summary="获取报告列表")
async def get_report_list(limit: int = Query(30, description="返回数量")):
    """获取已生成的报告列表（按日期倒序）"""
    data = await report_generator.get_report_list(limit)
    return ResponseBase(data=data)


@router.get("/detail", summary="获取报告详情")
async def get_report_detail(date: str = Query(..., description="交易日期")):
    """获取指定日期的报告详细内容（Markdown格式）"""
    data = await report_generator.get_report(date)
    if not data:
        return ResponseBase(code=500, message=f"未找到 {date} 的报告")
    return ResponseBase(data=data)
