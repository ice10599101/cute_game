"""服务层初始化"""
from app.services.data_downloader import data_downloader
from app.services.analysis import analysis_service
from app.services.report_generator import report_generator
from app.services.watchlist_service import watchlist_service

__all__ = [
    "data_downloader",
    "analysis_service",
    "report_generator",
    "watchlist_service",
]
