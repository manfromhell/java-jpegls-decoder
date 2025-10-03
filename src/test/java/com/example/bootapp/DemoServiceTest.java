package com.example.bootapp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DemoServiceTest {

    @Test
    void hello() {
        DemoService demoService = new DemoService();
        demoService.hello();
    }
}