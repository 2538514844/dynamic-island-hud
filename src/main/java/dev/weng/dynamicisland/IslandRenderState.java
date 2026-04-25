package dev.weng.dynamicisland;

record IslandRenderState(float x, float y, float width, float height, float alpha) {
    float centerX() {
        return x + width / 2.0F;
    }

    float centerY() {
        return y + height / 2.0F;
    }
}
