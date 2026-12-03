package com.carpass.service_api.web.dto.admin;

import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.web.dto.common.AddressRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Payload de onboarding rapido de uma oficina pelo administrador da plataforma.
 */
public record AdminCreateWorkshopRequest(

		@NotBlank(message = "Informe o nome fantasia da oficina")
		@Size(max = 150)
		String tradeName,

		@Size(max = 150)
		String corporateName,

		@NotBlank(message = "Informe o CNPJ")
		@Pattern(regexp = "\\d{14}", message = "O CNPJ deve conter 14 digitos, sem pontuacao")
		String cnpj,

		@Size(max = 80)
		@Pattern(regexp = "^$|^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug deve conter apenas letras minusculas, numeros e hifens")
		String slug,

		@Size(max = 30)
		String workshopPhone,

		@Email(message = "E-mail da oficina invalido")
		@Size(max = 180)
		String workshopEmail,

		@Valid
		AddressRequest address,

		WorkshopStatus status,

		@Min(1)
		@Max(365)
		Integer trialDays,

		@NotNull(message = "Informe os dados do proprietario")
		@Valid
		OwnerPayload owner) {

	public record OwnerPayload(
			@NotBlank(message = "Informe o nome do proprietario")
			@Size(max = 80)
			String firstName,

			@Size(max = 80)
			String lastName,

			@NotBlank(message = "Informe o e-mail do proprietario")
			@Email(message = "E-mail do proprietario invalido")
			@Size(max = 180)
			String email,

			@Size(max = 30)
			String phone,

			@Size(min = 6, max = 100, message = "A senha temporaria deve ter entre 6 e 100 caracteres")
			String temporaryPassword) {
	}
}
