package br.com.fiap.mcpdev.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserJson(Integer id, String name, String email, AddressJson address) {
}
