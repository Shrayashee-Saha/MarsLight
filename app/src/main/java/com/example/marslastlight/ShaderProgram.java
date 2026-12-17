package com.example.marslastlight;

import android.opengl.GLES20;

/** Compiles and links a vertex and fragment shader and looks up their variables by name. */
public class ShaderProgram {

    public final int program;

    public ShaderProgram(String vertexSrc, String fragmentSrc) {
        int vs = compile(GLES20.GL_VERTEX_SHADER, vertexSrc);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSrc);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vs);
        GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);
        int[] status = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            throw new RuntimeException("Program link failed: " + GLES20.glGetProgramInfoLog(program));
        }
    }

    private static int compile(int type, String src) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, src);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            throw new RuntimeException("Shader compile failed: " + GLES20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    public void use() {
        GLES20.glUseProgram(program);
    }

    public int attrib(String name) {
        return GLES20.glGetAttribLocation(program, name);
    }

    public int uniform(String name) {
        return GLES20.glGetUniformLocation(program, name);
    }
}
