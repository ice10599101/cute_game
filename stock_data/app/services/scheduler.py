"""
定时任务调度器

使用 APScheduler 实现每日自动数据更新。
包括：股票数据下载、报告生成、预警检查等。
（已移除 Cookie 自动刷新任务，AKShare 无需 Cookie）
"""
from apscheduler.schedulers.asyncio import AsyncIOScheduler
from loguru import logger

from app.config import settings

_scheduler: AsyncIOScheduler | None = None


def start_scheduler():
    """启动定时任务调度器"""
    global _scheduler

    if _scheduler is not None:
        return

    _scheduler = AsyncIOScheduler(timezone="Asia/Shanghai")

    # 每日收盘后自动下载数据
    _scheduler.add_job(
        _daily_update_job,
        "cron",
        hour=settings.DAILY_UPDATE_HOUR,
        minute=settings.DAILY_UPDATE_MINUTE,
        id="daily_update",
        replace_existing=True,
        misfire_grace_time=3600,
    )

    _scheduler.start()
    logger.info(
        f"定时任务已启动: 每日数据更新 {settings.DAILY_UPDATE_HOUR}:{settings.DAILY_UPDATE_MINUTE}"
    )


def shutdown_scheduler():
    """关闭调度器"""
    global _scheduler
    if _scheduler:
        _scheduler.shutdown(wait=False)
        _scheduler = None
        logger.info("定时任务已关闭")


async def _daily_update_job():
    """每日数据更新任务（使用 AKShare）"""
    from datetime import datetime, timedelta

    from app.services.data_downloader import data_downloader
    from app.services.report_generator import report_generator
    from app.services.watchlist_service import watchlist_service

    # 获取最近的交易日
    today = datetime.now().strftime("%Y-%m-%d")

    logger.info(f"开始每日数据更新任务（AKShare）: {today}")

    try:
        # 1. 下载股票数据
        result = await data_downloader.download_daily_stock(date=today)
        if result.get("status") == "completed":
            logger.info(f"数据下载完成: {result.get('records', 0)} 条记录")

            # 2. 生成每日报告
            report = await report_generator.generate_report(date=today)
            logger.info(f"报告生成: {'成功' if 'error' not in report else '失败'}")

            # 3. 检查预警
            alerts = await watchlist_service.check_alerts(date=today)
            if alerts:
                logger.info(f"触发预警: {len(alerts)} 条")
            else:
                logger.info("无预警触发")
        else:
            logger.warning(f"数据下载失败: {result.get('errors', [])}")

    except Exception as e:
        logger.error(f"每日更新任务异常: {e}")
