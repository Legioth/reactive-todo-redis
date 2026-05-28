package com.example.demo;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.data.redis.connection.ReactiveRedisConnection;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.stereotype.Service;

import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.shared.SharedMapSignal;
import com.vaadin.flow.signals.shared.SharedValueSignal;

import reactor.core.Disposable;
import reactor.core.scheduler.Schedulers;

@Service
public class TodoService implements DisposableBean {
    private final SharedMapSignal<Todo> map = new SharedMapSignal<>(Todo.class);

    private final Signal<List<SharedValueSignal<Todo>>> list = Signal.cached(() -> {
        Map<String, SharedValueSignal<Todo>> snapshot = map.get();
        return List.copyOf(snapshot.values());
    });

    private final TodoRepo repo;

    private final ReactiveRedisTemplate<String, String> template;

    private final Disposable subscribe;

    public TodoService(TodoRepo repo, ReactiveRedisConnectionFactory factory) {
        this.repo = repo;
        
        repo.findAll().forEach(todo -> map.put(todo.getId(), todo));
        
        try (ReactiveRedisConnection connection = factory.getReactiveConnection()) {
            connection.serverCommands().setConfig("notify-keyspace-events", "KA").block();
        }

        template = new ReactiveRedisTemplate<>(factory, RedisSerializationContext.string());

        KeySetView<String, Boolean> delCandidates = ConcurrentHashMap.newKeySet();
        KeySetView<String, Boolean> addCandidates = ConcurrentHashMap.newKeySet();
        subscribe = template.listenToPattern("__keyspace@*").publishOn(Schedulers.single()).subscribe(message -> {
            String channel = message.getChannel();
            String id = channel.substring(channel.lastIndexOf(':') + 1);
            
            String cmd = message.getMessage();
            switch (cmd) {
            case "del" -> {
                delCandidates.add(id);
            }
            case "srem" -> {
                delCandidates.forEach(candidate -> {
                    delCandidates.remove(candidate);
                    if (!repo.existsById(candidate)) {
                        map.remove(candidate);
                    }
                });
            }
            case "hset" -> {
                repo.findById(id).ifPresentOrElse(todo -> {
                    delCandidates.remove(id);
                    addCandidates.remove(id);
                    map.put(id, todo);
                }, () -> addCandidates.add(id));
            }
            case "sadd" -> {
                addCandidates.forEach(candidate -> {
                    repo.findById(candidate).ifPresent(todo -> {
                        addCandidates.remove(candidate);
                        map.put(candidate, todo);
                    });
                });
            }
            }
        });
        }

    public void save(Todo todo) {
        todo = repo.save(todo);
    }

    public void remove(Todo todo) {
        repo.delete(todo);
    }

    public Signal<List<SharedValueSignal<Todo>>> getTodos() {
        return list;
    }

    @Override
    public void destroy() throws Exception {
        subscribe.dispose();
    }
}
