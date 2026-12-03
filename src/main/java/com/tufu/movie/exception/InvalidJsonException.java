package com.tufu.movie.exception;

public class InvalidJsonException extends RuntimeException{
	
	public InvalidJsonException(String message) {
		super(message);
	}
}
