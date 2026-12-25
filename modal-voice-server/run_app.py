"""Runs one request through a web app without a network, handing its answer back piece by piece."""
import asyncio


async def run_app(app, method, path, query="", headers=(), body=b""):
    """Yields (status, [(name, value), ...]) first, then the body as it's made."""
    out: asyncio.Queue = asyncio.Queue()
    asked = False

    async def receive():
        nonlocal asked
        if asked:
            await asyncio.Event().wait()  # nothing more to say; the request ends when the answer does
        asked = True
        return {"type": "http.request", "body": body, "more_body": False}

    scope = {"type": "http", "asgi": {"version": "3.0"}, "http_version": "1.1", "method": method, "scheme": "https",
             "path": path, "raw_path": path.encode(), "root_path": "", "query_string": query.encode(),
             "headers": [(k.lower().encode(), v.encode("latin-1")) for k, v in headers],
             "client": None, "server": ("voice", 443)}

    async def work():
        try:
            await app(scope, receive, out.put)
            await out.put(None)
        except Exception as e:  # noqa: BLE001 - handed to the reader below
            await out.put(e)

    task = asyncio.create_task(work())
    try:
        while (m := await out.get()) is not None:
            if isinstance(m, Exception):
                raise RuntimeError(f"the voice program failed: {m!r}")
            if m["type"] == "http.response.start":
                yield m["status"], [(k.decode().lower(), v.decode("latin-1")) for k, v in m.get("headers", [])]
            elif m.get("body"):
                yield m["body"]
    finally:
        task.cancel()
