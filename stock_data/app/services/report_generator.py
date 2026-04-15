"""报告生成服务 — 返回结构化数据，支持前端直接渲染"""
from datetime import datetime
from typing import Optional

from loguru import logger
from sqlalchemy import select

from app.database import async_session
from app.models import DailyReport
from app.services.analysis import analysis_service


class ReportGenerator:

    async def generate_report(self, date: str) -> dict:
        market = await analysis_service.get_market_overview(date)
        limit_up = await analysis_service.get_limit_up_analysis(date)
        limit_down = await analysis_service.get_limit_down_analysis(date)
        sector = await analysis_service.get_sector_statistics(date)
        capital = await analysis_service.get_capital_flow(date)
        dragon_tiger = await analysis_service.get_dragon_tiger(date)
        sentiment = await analysis_service.get_market_sentiment(date)
        index_quotes = await analysis_service.get_index_quotes(date)

        if "error" in market:
            return market

        report_data = self._build_structured(
            date, market, limit_up, limit_down, sector, capital,
            dragon_tiger, sentiment, index_quotes,
        )

        md_content = self._build_markdown(report_data)

        async with async_session() as session:
            stmt = select(DailyReport).where(DailyReport.trade_date == date)
            result = await session.execute(stmt)
            existing = result.scalar_one_or_none()

            if existing:
                existing.title = report_data["title"]
                existing.content_md = md_content
                existing.up_count = market.get("up_count", 0)
                existing.down_count = market.get("down_count", 0)
                existing.limit_up_count = market.get("limit_up_count", 0)
                existing.limit_down_count = market.get("limit_down_count", 0)
                existing.avg_change = market.get("avg_change", 0)
            else:
                report = DailyReport(
                    trade_date=date,
                    title=report_data["title"],
                    content_md=md_content,
                    up_count=market.get("up_count", 0),
                    down_count=market.get("down_count", 0),
                    limit_up_count=market.get("limit_up_count", 0),
                    limit_down_count=market.get("limit_down_count", 0),
                    avg_change=market.get("avg_change", 0),
                )
                session.add(report)

            await session.commit()

        return report_data

    async def get_report(self, date: str) -> Optional[dict]:
        market = await analysis_service.get_market_overview(date)
        if "error" in market:
            return None

        limit_up = await analysis_service.get_limit_up_analysis(date)
        limit_down = await analysis_service.get_limit_down_analysis(date)
        sector = await analysis_service.get_sector_statistics(date)
        capital = await analysis_service.get_capital_flow(date)
        dragon_tiger = await analysis_service.get_dragon_tiger(date)
        sentiment = await analysis_service.get_market_sentiment(date)
        index_quotes = await analysis_service.get_index_quotes(date)

        return self._build_structured(
            date, market, limit_up, limit_down, sector, capital,
            dragon_tiger, sentiment, index_quotes,
        )

    async def get_report_list(self, limit: int = 30) -> list:
        async with async_session() as session:
            stmt = select(DailyReport).order_by(DailyReport.trade_date.desc()).limit(limit)
            result = await session.execute(stmt)
            reports = result.scalars().all()

            return [
                {
                    "trade_date": r.trade_date,
                    "title": r.title,
                    "up_count": r.up_count,
                    "down_count": r.down_count,
                    "limit_up_count": r.limit_up_count,
                    "limit_down_count": r.limit_down_count,
                    "avg_change": r.avg_change,
                    "created_at": str(r.created_at),
                }
                for r in reports
            ]

    def _build_structured(self, date: str, market: dict, limit_up: dict,
                          limit_down: dict, sector: dict, capital: dict,
                          dragon_tiger: dict,
                          sentiment: dict, index_quotes: list) -> dict:
        up_ratio = market.get("up_ratio", 50)
        avg_change = market.get("avg_change", 0)
        limit_up_count = market.get("limit_up_count", 0)

        if up_ratio >= 70 and avg_change > 1:
            sentiment_text = "强势上涨"
            sentiment_icon = "🔥"
            sentiment_color = "#f56c6c"
        elif up_ratio >= 55:
            sentiment_text = "偏强震荡"
            sentiment_icon = "📈"
            sentiment_color = "#e6a23c"
        elif up_ratio >= 45:
            sentiment_text = "窄幅震荡"
            sentiment_icon = "📊"
            sentiment_color = "#909399"
        elif up_ratio >= 30:
            sentiment_text = "偏弱震荡"
            sentiment_icon = "📉"
            sentiment_color = "#409eff"
        else:
            sentiment_text = "弱势下跌"
            sentiment_icon = "❄️"
            sentiment_color = "#67c23a"

        limit_up_list = limit_up.get("limit_up_list", [])
        board_ladder = {}
        for s in limit_up_list:
            days = s.get("consecutive_days", 1) or 1
            if days >= 2:
                board_ladder.setdefault(days, []).append({
                    "code": s["code"], "name": s["name"],
                    "close_change": s.get("close_change"),
                    "industry": s.get("industry", ""),
                    "board_info": s.get("board_info", ""),
                })
        board_ladder = dict(sorted(board_ladder.items(), reverse=True))

        industry_hot = []
        for name, count in limit_up.get("limit_up_by_industry", {}).items():
            industry_hot.append({"name": name, "count": count})
        industry_hot.sort(key=lambda x: x["count"], reverse=True)

        return {
            "date": date,
            "title": f"A股复盘 · {date}",
            "generated_at": datetime.now().strftime("%Y-%m-%d %H:%M"),
            "estimated": False,
            "market": {
                "total": market.get("total", 0),
                "up_count": market.get("up_count", 0),
                "down_count": market.get("down_count", 0),
                "flat_count": market.get("flat_count", 0),
                "limit_up_count": limit_up_count,
                "limit_down_count": market.get("limit_down_count", 0),
                "up_ratio": up_ratio,
                "avg_change": avg_change,
                "sentiment": sentiment_text,
                "sentiment_icon": sentiment_icon,
                "sentiment_color": sentiment_color,
            },
            "index_quotes": index_quotes,
            "limit_up": {
                "count": limit_up.get("limit_up_count", 0),
                "broken_count": limit_up.get("broken_board_count", 0),
                "seal_ratio": round(
                    (limit_up.get("limit_up_count", 0) - limit_up.get("broken_board_count", 0))
                    / max(limit_up.get("limit_up_count", 1), 1) * 100, 0
                ),
                "by_type": limit_up.get("limit_up_by_type", {}),
                "industry_hot": industry_hot[:10],
                "board_ladder": board_ladder,
                "list": limit_up_list[:30],
            },
            "limit_down": {
                "count": limit_down.get("limit_down_count", 0),
                "list": limit_down.get("limit_down_list", [])[:20],
            },
            "sector": {
                "top_industries": sector.get("top_industries", [])[:10],
                "top_concepts": sector.get("top_concepts", [])[:10],
                "bottom_industries": sector.get("bottom_industries", [])[:5],
                "bottom_concepts": sector.get("bottom_concepts", [])[:5],
            },
            "capital": {
                "total_inflow": capital.get("total_inflow", 0),
                "total_outflow": capital.get("total_outflow", 0),
                "net_inflow": capital.get("net_inflow", 0),
                "industry_top": capital.get("industry_flow", [])[:10],
                "concept_top": capital.get("concept_flow", [])[:10],
            },
            "dragon_tiger": {
                "count": dragon_tiger.get("count", 0),
                "total_net_buy": dragon_tiger.get("total_net_buy", 0),
                "top_list": dragon_tiger.get("list", [])[:10],
            },
            "sentiment": sentiment,
        }

    def _build_markdown(self, data: dict) -> str:
        lines = []
        d = data
        lines.append(f"# {d['title']}")
        lines.append(f"\n**生成时间**: {d['generated_at']}")
        lines.append("\n---\n")

        if d.get("index_quotes"):
            lines.append("## 大盘指数\n")
            for idx in d["index_quotes"]:
                change = idx.get("change_pct", 0)
                arrow = "🔺" if change > 0 else "🔻" if change < 0 else "➖"
                lines.append(f"- **{idx['name']}**: {arrow} {change:+.2f}% (收盘 {idx.get('close_price', '-')})")
            lines.append("")

        m = d["market"]
        lines.append("## 市场概况\n")
        lines.append(f"- 市场情绪: {m['sentiment_icon']} {m['sentiment']}")
        lines.append(f"- 上涨 {m['up_count']} 只 / 下跌 {m['down_count']} 只 / 平盘 {m['flat_count']} 只")
        lines.append(f"- 涨停 {m['limit_up_count']} 只 / 跌停 {m['limit_down_count']} 只")
        lines.append(f"- 上涨占比 {m['up_ratio']}% / 平均涨幅 {m['avg_change']:+.2f}%")

        if d.get("sentiment", {}).get("has_data"):
            s = d["sentiment"]
            lines.append(f"- 恐贪指数: **{s['fear_greed_index']}** ({s['sentiment_label']})")
            lines.append(f"- 涨超3%占比: {s['market_breadth']}%")
            lines.append(f"- 平均成交额: {s.get('avg_amount', 0)}亿")
            lines.append(f"- 涨跌停比: {s['zt_dt_ratio']}")

        lu = d["limit_up"]
        lines.append(f"\n## 涨停复盘\n")
        lines.append(f"涨停 **{lu['count']}** 只 | 炸板 **{lu['broken_count']}** 只 | 封板率 **{lu['seal_ratio']}%**\n")

        if lu.get("board_ladder"):
            lines.append("### 连板梯队\n")
            for days, stocks in sorted(lu["board_ladder"].items(), reverse=True):
                names = "、".join(s["name"] for s in stocks)
                lines.append(f"- **{days}连板**: {names}")

        if lu.get("industry_hot"):
            lines.append("\n### 行业热点\n")
            for item in lu["industry_hot"][:10]:
                lines.append(f"- {item['name']}: {item['count']}只涨停")

        if d.get("dragon_tiger", {}).get("count", 0) > 0:
            dt = d["dragon_tiger"]
            lines.append(f"\n## 龙虎榜\n")
            lines.append(f"上榜 **{dt['count']}** 只 | 净买入 **{dt['total_net_buy']:.2f}亿**\n")
            for item in dt.get("top_list", [])[:10]:
                lines.append(f"- {item['name']}({item['code']}): 净买入 {item['net_buy']:.2f}亿 — {item.get('reason', '')}")

        ld = d["limit_down"]
        if ld.get("list"):
            lines.append("\n## 跌停股票\n")
            lines.append("| 代码 | 名称 | 跌幅 | 行业 |")
            lines.append("|------|------|------|------|")
            for s in ld["list"]:
                lines.append(f"| {s['code']} | {s['name']} | {s.get('close_change', 0):+.2f}% | {s.get('industry', '')} |")

        sc = d["sector"]
        lines.append("\n## 板块涨跌\n")
        if sc.get("top_industries"):
            lines.append("### 行业涨幅 TOP10\n")
            for i, s in enumerate(sc["top_industries"], 1):
                lines.append(f"{i}. **{s['name']}** {s['avg_change']:+.2f}%")
        if sc.get("top_concepts"):
            lines.append("\n### 概念涨幅 TOP10\n")
            for i, s in enumerate(sc["top_concepts"], 1):
                lines.append(f"{i}. **{s['name']}** {s['avg_change']:+.2f}%")

        cf = d["capital"]
        lines.append("\n## 资金流向\n")
        lines.append(f"净流入: **{cf['net_inflow']:.2f}亿**\n")
        if cf.get("industry_top"):
            lines.append("### 行业资金 TOP10\n")
            for i, s in enumerate(cf["industry_top"], 1):
                lines.append(f"{i}. {s['name']} 净流入 {s['net_inflow']:.2f}亿")

        lines.append("\n---\n")
        lines.append("*报告由萌友股票系统自动生成*")
        return "\n".join(lines)


report_generator = ReportGenerator()
