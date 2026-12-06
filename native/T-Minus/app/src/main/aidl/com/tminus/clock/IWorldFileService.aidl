package com.tminus.clock;
interface IWorldFileService {
    String readWorld(String world) = 1;
    void destroy() = 16777114;
}