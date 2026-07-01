package com.therapy.earsforyou.exceptions;

public class BadRequestException extends RuntimeException{
public BadRequestException(String message){
    super(message);
}
}
