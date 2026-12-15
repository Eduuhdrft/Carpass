package com.carpass.service_api.web.dto.workshop;

import java.util.UUID;

import com.carpass.service_api.domain.enums.Role;
import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.domain.model.WorkshopMember;

/**
 * Perfil ativo dentro da oficina atual, exibido no menu de troca rapida de conta.
 */
public record WorkshopProfileOption(
		UUID userId,
		String fullName,
		String email,
		Role role,
		String roleLabel,
		boolean current,
		boolean pendingFirstLogin) {

	public static WorkshopProfileOption from(WorkshopMember member, UUID currentUserId) {
		User user = member.getUser();
		return new WorkshopProfileOption(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				member.getRole(),
				member.getRole().getLabel(),
				user.getId().equals(currentUserId),
				user.isMustChangePassword());
	}
}
