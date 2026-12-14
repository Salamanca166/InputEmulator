package com.example.emu;

interface IInjector {
    void exec(String cmd);
    void destroy() = 16777114;
}
