# -*- coding: utf-8 -*-
T = {}
def add(k, th, en):
    assert k not in T, k
    T[k] = (th, en)

add("ui.ok", "ตกลง", "OK")
