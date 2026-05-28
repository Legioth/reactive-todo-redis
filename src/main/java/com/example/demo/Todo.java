package com.example.demo;

import org.springframework.data.redis.core.RedisHash;

@RedisHash("todo")
public class Todo {
    private String id;
    private String task;
    private boolean done;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTask() {
        return task;
    }

    public void setTask(String task) {
        this.task = task;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }
}
