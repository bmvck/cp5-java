package br.com.fiap.mcpdev.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PostJson(Integer id, String title) {
}
