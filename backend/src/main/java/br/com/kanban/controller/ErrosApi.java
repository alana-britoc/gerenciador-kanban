package br.com.kanban.controller;

import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.kanban.service.ColunaCheiaException;

/** Erros de todas as rotas da API, devolvidos como texto simples para o front mostrar. */
@RestControllerAdvice
public class ErrosApi {

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String naoEncontrado(NoSuchElementException e) {
        return e.getMessage();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String invalido(IllegalArgumentException e) {
        return e.getMessage();
    }

    @ExceptionHandler(ColunaCheiaException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String colunaCheia(ColunaCheiaException e) {
        return e.getMessage();
    }
}
