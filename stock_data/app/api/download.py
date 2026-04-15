"""数据下载相关API路由"""
import asyncio

from fastapi import APIRouter, Query, BackgroundTasks

from app.schemas import ResponseBase, DownloadRequest
from app.services.data_downloader import data_downloader
from loguru import logger

router = APIRouter(prefix="/download", tags=["数据下载"])


_task_store: dict = {}


@router.post("/daily-stock", summary="下载股票日线数据")
async def download_daily_stock(
    request: DownloadRequest,
    background_tasks: BackgroundTasks,
):
    """
    下载指定日期的股票日线数据到数据库（使用 AKShare）。
    包含：基本行情、涨停/跌停/炸板信息。
    可选 overwrite=True 覆盖已有数据。
    """
    task_id = f"stock_{request.date}"

    # 如果任务正在运行，拒绝重复提交
    if task_id in _task_store and _task_store[task_id].get("status") == "running":
        return ResponseBase(code=500, message="该日期数据正在下载中，请勿重复提交")

    _task_store[task_id] = {"status": "running", "progress": 0, "message": "开始下载（AKShare）..."}

    async def _run():
        """后台任务：执行下载并更新任务状态"""
        try:
            result = await data_downloader.download_daily_stock(
                date=request.date,
                overwrite=request.overwrite,
            )
            _task_store[task_id] = result
        except Exception as e:
            logger.error(f"下载任务异常: {e}")
            _task_store[task_id] = {
                "status": "failed",
                "message": f"下载失败: {e}",
                "errors": [str(e)],
            }

    background_tasks.add_task(_run)
    return ResponseBase(data={"task_id": task_id, "status": "started"})


@router.get("/task-status", summary="查询下载任务状态")
async def get_task_status(task_id: str = Query(..., description="任务ID")):
    """查询数据下载任务的进度和状态"""
    if task_id not in _task_store:
        return ResponseBase(code=500, message="任务不存在")
    return ResponseBase(data=_task_store[task_id])


@router.get("/tasks", summary="获取所有下载任务")
async def list_tasks():
    """获取所有下载任务列表"""
    return ResponseBase(data=_task_store)
