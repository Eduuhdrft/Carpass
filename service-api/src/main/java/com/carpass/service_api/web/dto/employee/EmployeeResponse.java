package com.carpass.service_api.web.dto.employee;

import java.time.LocalDateTime;
import java.util.UUID;

import com.carpass.service_api.domain.enums.Role;
import com.carpass.service_api.domain.model.Employee;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Funcionario devolvido pela API.
 *
 * @param hasSystemAccess indica se ha uma conta de login vinculada
 * @param pendingFirstLogin indica se o colaborador ainda precisa trocar a senha temporaria
 * @param temporaryPassword retornada uma unica vez no momento em que o acesso temporario e gerado
 * @param mailDeliveryEnabled indica no disparo de convite se o SMTP esta habilitado para entrega
 */
public record EmployeeResponse(UUID id, String name, Role role, String roleLabel, String specialty, String phone,
		String email, UUID userId, boolean hasSystemAccess, boolean pendingFirstLogin, boolean active,
		LocalDateTime createdAt,
		@JsonInclude(JsonInclude.Include.NON_NULL) String temporaryPassword,
		@JsonInclude(JsonInclude.Include.NON_NULL) Boolean mailDeliveryEnabled) {

	public static EmployeeResponse from(Employee employee) {
		return of(employee, null, null);
	}

	public static EmployeeResponse withAccessDelivery(Employee employee, String temporaryPassword,
			boolean mailDeliveryEnabled) {
		return of(employee, temporaryPassword, mailDeliveryEnabled);
	}

	private static EmployeeResponse of(Employee employee, String temporaryPassword, Boolean mailDeliveryEnabled) {
		UUID userId = employee.getUser() == null ? null : employee.getUser().getId();
		boolean pending = employee.getUser() != null && employee.getUser().isMustChangePassword();
		return new EmployeeResponse(employee.getId(), employee.getName(), employee.getRole(),
				employee.getRole().getLabel(), employee.getSpecialty(), employee.getPhone(), employee.getEmail(),
				userId, userId != null, pending, employee.isActive(), employee.getCreatedAt(), temporaryPassword,
				mailDeliveryEnabled);
	}
}
