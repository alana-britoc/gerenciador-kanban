package br.com.kanban.service;

/** O que a lista de quadros devolve: o quadro e quantos cartões ele tem. */
public record QuadroResumo(long id, String nome, long cartoes) {}