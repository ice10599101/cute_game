"""全局配置"""
import os
from pathlib import Path
from pydantic_settings import BaseSettings

# 项目根目录
BASE_DIR = Path(__file__).resolve().parent.parent


class Settings(BaseSettings):
    """应用配置"""

    # 数据库
    DATABASE_URL: str = f"sqlite+aiosqlite:///{BASE_DIR / 'stock_data.db'}"

    # 文件路径
    DATA_DIR: str = str(BASE_DIR / "data")
    KLINE_DIR: str = str(BASE_DIR / "data" / "kline")
    REPORT_DIR: str = str(BASE_DIR / "reports")

    # 服务
    HOST: str = "0.0.0.0"
    PORT: int = 8000
    DEBUG: bool = True

    # 定时任务
    SCHEDULER_ENABLED: bool = True
    DAILY_UPDATE_HOUR: int = 15
    DAILY_UPDATE_MINUTE: int = 35

    # 排除的通用概念
    EXCLUDE_CONCEPTS: set[str] = {
        "融资融券", "国企改革", "深股通", "沪股通", "MSCI概念", "富时罗素",
        "标普道琼斯A股", "央企国企改革", "专精特新", "独角兽概念",
        "预盈预增", "送转填权", "高送转", "员工持股", "股权激励",
        "新股与次新股", "注册制次新股", "核准制次新股",
        "转债股", "锂电池", "新能源汽车", "华为概念",
        "国家大基金持股", "同花顺漂亮100", "同花顺全A",
        "同花顺中证100", "沪深300", "中证500", "上证180",
        "白马股", "蓝筹股", "大盘股", "中盘股", "小盘股",
    }

    # 涨跌幅阈值
    NORMAL_LIMIT: float = 10.0
    ST_LIMIT: float = 5.0
    GEM_LIMIT: float = 20.0  # 创业板/科创板

    model_config = {
        "env_file": str(BASE_DIR / ".env"),
        "env_file_encoding": "utf-8",
        "extra": "ignore",
    }


settings = Settings()


def ensure_dirs():
    """确保必要目录存在"""
    for d in [settings.DATA_DIR, settings.KLINE_DIR, settings.REPORT_DIR]:
        os.makedirs(d, exist_ok=True)
