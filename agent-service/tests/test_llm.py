import pytest

from app.llm import build_draft_prompt, parse_draft


def test_build_draft_prompt_contains_inputs():
    p = build_draft_prompt("500ml 不锈钢保温杯", 3, "杯具")
    assert "500ml 不锈钢保温杯" in p
    assert "杯具" in p


def test_parse_draft_valid():
    d = parse_draft('{"name":"保温杯","subtitle":"","detail":"","price":89,"stock":100,"specs":"{}"}')
    assert d.name == "保温杯"
    assert d.price == 89
    assert d.stock == 100


def test_parse_draft_invalid_raises():
    with pytest.raises(ValueError, match="草稿解析失败"):
        parse_draft("不是 JSON")


def test_parse_draft_missing_field_raises():
    with pytest.raises(ValueError, match="草稿解析失败"):
        parse_draft('{"name":"保温杯"}')
