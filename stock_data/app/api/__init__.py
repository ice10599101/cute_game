"""API路由汇总"""
from fastapi import APIRouter
from app.api.stocks import router as stocks_router
from app.api.download import router as download_router
from app.api.reports import router as reports_router
from app.api.watchlist import router as watchlist_router

api_router = APIRouter(prefix="/api")

api_router.include_router(stocks_router)
api_router.include_router(download_router)
api_router.include_router(reports_router)
api_router.include_router(watchlist_router)
