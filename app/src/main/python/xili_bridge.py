"""TVBox / OK 影视 Python 爬虫桥接层。所有异常均转为 JSON，避免原生界面崩溃。"""
import hashlib
import json
import sys
import threading
import traceback
import types

_spiders = {}
_lock = threading.RLock()


def _json(value):
    if value is None:
        value = {}
    return json.dumps(value, ensure_ascii=False, default=str)


def _error(action, error):
    traceback.print_exc()
    return _json({
        "class": [],
        "list": [],
        "page": 1,
        "pagecount": 1,
        "url": "",
        "header": {},
        "error": "%s: %s" % (action, str(error)[:300]),
    })


def _spider(key, api, source, ext):
    cache_key = api or key
    if cache_key in _spiders:
        return _spiders[cache_key]

    digest = hashlib.sha256((api or key).encode("utf-8", "ignore")).hexdigest()[:16]
    module_name = "xili_spider_" + digest
    module = types.ModuleType(module_name)
    module.__file__ = api or (key + ".py")
    module.__package__ = ""
    sys.modules[module_name] = module
    exec(compile(source, module.__file__, "exec"), module.__dict__)
    spider_class = module.__dict__.get("Spider")
    if spider_class is None:
        raise ValueError("脚本中没有 Spider 类")
    spider = spider_class()
    try:
        spider.init(ext or "")
    except Exception:
        # 部分爬虫把 init 当作可选配置；初始化失败时仍尝试无配置运行。
        traceback.print_exc()
    _spiders[cache_key] = spider
    return spider


def dispatch(action, key, api, source, ext, arg1="", arg2=""):
    with _lock:
        try:
            spider = _spider(key, api, source, ext)
            if action == "home":
                result = spider.homeContent(True) or {}
                if "list" not in result and hasattr(spider, "homeVideoContent"):
                    try:
                        videos = spider.homeVideoContent() or {}
                        if isinstance(videos, dict):
                            result["list"] = videos.get("list") or []
                    except Exception:
                        traceback.print_exc()
                return _json(result)
            if action == "category":
                return _json(spider.categoryContent(arg1, arg2 or "1", True, {}))
            if action == "search":
                return _json(spider.searchContent(arg1, False, arg2 or "1"))
            if action == "detail":
                return _json(spider.detailContent([arg1]))
            if action == "play":
                return _json(spider.playerContent("", arg1, []))
            raise ValueError("未知操作: " + str(action))
        except Exception as exc:
            return _error(action, exc)
