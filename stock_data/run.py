"""启动脚本 — 兼容 Python 3.14 Windows asyncio"""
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
import argparse
import uvicorn

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="StockData 后端服务")
    parser.add_argument("--host", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=8000)
    parser.add_argument("--reload", action="store_true", default=False)
    args = parser.parse_args()

    if sys.platform == "win32":
        import selectors
        config = uvicorn.Config(
            "app.main:app",
            host=args.host,
            port=args.port,
            reload=args.reload,
        )
        server = uvicorn.Server(config)
        loop = asyncio.SelectorEventLoop(selectors.SelectSelector())
        asyncio.set_event_loop(loop)
        loop.run_until_complete(server.serve())
    else:
        uvicorn.run(
            "app.main:app",
            host=args.host,
            port=args.port,
            reload=args.reload,
        )
