package com.example.marslastlight;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** A dynamic buffer of positions (x, y, z), used for lines and dust points. */
public class LineBuffer {

    private final int vbo;
    private int count = 0;

    public LineBuffer() {
        int[] b = new int[1];
        GLES20.glGenBuffers(1, b, 0);
        vbo = b[0];
    }

    /** Uploads the first `vertexCount` positions from data (3 floats each). */
    public void update(float[] data, int vertexCount) {
        count = vertexCount;
        FloatBuffer fb = ByteBuffer.allocateDirect(Math.max(1, vertexCount) * 3 * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        fb.put(data, 0, vertexCount * 3).position(0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertexCount * 3 * 4, fb, GLES20.GL_DYNAMIC_DRAW);
    }

    public void draw(ShaderProgram p, int mode) {
        int aPos = p.attrib("aPos");
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, 0);
        GLES20.glDrawArrays(mode, 0, count);
        GLES20.glDisableVertexAttribArray(aPos);
    }
}
