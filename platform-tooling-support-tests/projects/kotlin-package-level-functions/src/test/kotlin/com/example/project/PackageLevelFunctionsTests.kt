package com.example.project

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail

@BeforeAll
fun beforeAll(){
    print("BeforeAll")
}

@BeforeEach
fun beforeEach(){
    print("beforeEach")
}

@Test
fun test(){
    fail { "expected" }
}