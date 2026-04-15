"""
StockData 后端服务主入口

FastAPI 应用，提供股票数据下载、分析、报告生成等 API。
启动方式：uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
"""
import sys

if sys.platform == "win32":
    try:
        import _overlapped
    except OSError:
        import types
        _m = types.ModuleType("_overlapped")
        _m.INVALID_HANDLE_VALUE = -1
        _m.NULL = 0
        _m.INFINITE = 0xFFFFFFFF
        _m.CreateIoCompletionPort = lambda *a, **k: -1
        _m.GetQueuedCompletionStatus = lambda *a, **k: (0, 0, 0)
        _m.PostQueuedCompletionStatus = lambda *a, **k: True
        _m.CreateEvent = lambda *a, **k: -1
        _m.SetEvent = lambda *a, **k: True
        _m.ResetEvent = lambda *a, **k: True
        _m.CloseHandle = lambda *a, **k: True
        _m.CancelIoEx = lambda *a, **k: True
        _m.OVERLAPPED = type("OVERLAPPED", (), {})
        sys.modules["_overlapped"] = _m
    import asyncio

from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from loguru import logger

from app.config import settings, ensure_dirs
from app.database import init_db, close_db
from app.api import api_router


@asynccontextmanager
async def lifespan(app: FastAPI):
    """应用生命周期管理"""
    # 启动时
    logger.info("StockData 服务启动中...")
    ensure_dirs()
    await init_db()
    logger.info("数据库初始化完成")

    # 启动定时任务（可选）
    if settings.SCHEDULER_ENABLED:
        from app.services.scheduler import start_scheduler

        start_scheduler()
        logger.info("定时任务已启动")

    yield

    # 关闭时
    logger.info("StockData 服务关闭中...")
    if settings.SCHEDULER_ENABLED:
        from app.services.scheduler import shutdown_scheduler

        shutdown_scheduler()
    await close_db()
    logger.info("数据库连接已关闭")


# 创建 FastAPI 应用
app = FastAPI(
    title="StockData API",
    description="股票数据分析平台 — 提供数据下载、涨停复盘、板块统计、报告生成等功能",
    version="1.0.0",
    lifespan=lifespan,
)

# CORS 中间件（允许前端跨域访问）
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 注册 API 路由
app.include_router(api_router)


@app.get("/", summary="健康检查")
async def root():
    """根路径，返回服务状态"""
    return {
        "service": "StockData API",
        "version": "1.0.0",
        "status": "running",
        "docs": "/docs",
    }


@app.get("/health", summary="健康检查")
async def health_check():
    """健康检查端点"""
    return {"status": "ok"}
