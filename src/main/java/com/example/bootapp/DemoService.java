package com.example.bootapp;

import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public class DemoService {

    public  String hello () {
        return  "hello";
    }

}
