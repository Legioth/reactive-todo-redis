package com.example.demo;

import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface TodoRepo extends KeyValueRepository<Todo, String> {

}
