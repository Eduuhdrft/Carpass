package com.carpass.service_api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.carpass.service_api.domain.model.Expense;
import com.carpass.service_api.domain.model.ExpenseCategory;
import com.carpass.service_api.domain.model.FixedExpense;
import com.carpass.service_api.domain.model.FixedExpenseWaiver;
import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.domain.model.Workshop;
import com.carpass.service_api.exception.BusinessException;
import com.carpass.service_api.repository.ExpenseCategoryRepository;
import com.carpass.service_api.repository.ExpenseRepository;
import com.carpass.service_api.repository.FixedExpenseRepository;
import com.carpass.service_api.repository.FixedExpenseWaiverRepository;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.CurrentUser;
import com.carpass.service_api.security.FinanceAccess;
import com.carpass.service_api.web.dto.expense.FixedExpenseRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseStatusRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseWaiveRequest;

@ExtendWith(MockitoExtension.class)
class FixedExpenseServiceImplTest {

	private static final UUID OFICINA = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final UUID CATEGORIA = UUID.randomUUID();

	@Mock
	private FixedExpenseRepository fixedExpenseRepository;
	@Mock
	private FixedExpenseWaiverRepository waiverRepository;
	@Mock
	private ExpenseRepository expenseRepository;
	@Mock
	private ExpenseCategoryRepository categoryRepository;
	@Mock
	private WorkshopRepository workshopRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private FinanceAccess financeAccess;
	@Mock
	private CurrentUser currentUser;

	private FixedExpenseServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new FixedExpenseServiceImpl(fixedExpenseRepository, waiverRepository, expenseRepository,
				categoryRepository, workshopRepository, userRepository, financeAccess, currentUser);
		lenient().when(currentUser.requireWorkshopId()).thenReturn(OFICINA);
		lenient().when(currentUser.requireId()).thenReturn(USUARIO);
	}

	@Test
	@DisplayName("ao criar custo fixo ativo lanca automaticamente no mes corrente")
	void createLaunchesInCurrentMonth() {
		Workshop w = new Workshop();
		w.setId(OFICINA);
		User u = new User();
		u.setId(USUARIO);
		ExpenseCategory cat = new ExpenseCategory();
		cat.setId(CATEGORIA);
		cat.setName("Funcionarios");

		when(workshopRepository.getReferenceById(OFICINA)).thenReturn(w);
		when(userRepository.getReferenceById(USUARIO)).thenReturn(u);
		when(categoryRepository.findByIdAndWorkshopId(CATEGORIA, OFICINA)).thenReturn(Optional.of(cat));
		when(fixedExpenseRepository.save(any())).thenAnswer(inv -> {
			FixedExpense fe = inv.getArgument(0);
			fe.setId(UUID.randomUUID());
			return fe;
		});
		when(expenseRepository.save(any())).thenAnswer(inv -> {
			Expense ex = inv.getArgument(0);
			ex.setId(UUID.randomUUID());
			return ex;
		});

		FixedExpenseResponse resp = service.create(
				new FixedExpenseRequest("Salario Atendente", new BigDecimal("2200.00"), 5, CATEGORIA, null, true, true));

		assertThat(resp.active()).isTrue();
		assertThat(resp.monthStatus()).isEqualTo("LAUNCHED");
		assertThat(resp.monthAmount()).isEqualByComparingTo("2200.00");
		verify(expenseRepository).save(any(Expense.class));
	}

	@Test
	@DisplayName("abonar no mes apaga o lancamento atual mas mantem custo fixo ativo")
	void waiveDeletesMonthExpenseAndKeepsActive() {
		UUID id = UUID.randomUUID();
		FixedExpense fe = sampleFixed(id, true);
		Expense currentExp = new Expense();
		currentExp.setId(UUID.randomUUID());
		String monthKey = YearMonth.now().toString();

		when(fixedExpenseRepository.findByIdAndWorkshopId(id, OFICINA)).thenReturn(Optional.of(fe));
		when(expenseRepository.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(OFICINA, id, monthKey))
				.thenReturn(Optional.of(currentExp));
		when(waiverRepository.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(OFICINA, id, monthKey))
				.thenReturn(Optional.empty());
		when(userRepository.getReferenceById(USUARIO)).thenReturn(new User());
		when(waiverRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		FixedExpenseResponse resp = service.waiveForMonth(id, new FixedExpenseWaiveRequest(null, "Atendente desligado"));

		verify(expenseRepository).delete(currentExp);
		ArgumentCaptor<FixedExpenseWaiver> cap = ArgumentCaptor.forClass(FixedExpenseWaiver.class);
		verify(waiverRepository).save(cap.capture());
		assertThat(cap.getValue().getCompetenceMonth()).isEqualTo(monthKey);
		assertThat(cap.getValue().getReason()).isEqualTo("Atendente desligado");
		assertThat(resp.active()).isTrue();
		assertThat(resp.monthStatus()).isEqualTo("WAIVED");
	}

	@Test
	@DisplayName("pausar com removeCurrentMonth remove cobranca atual e impede proximos meses")
	void pauseWithRemoveCurrentMonthDeletesExpense() {
		UUID id = UUID.randomUUID();
		FixedExpense fe = sampleFixed(id, true);
		Expense currentExp = new Expense();
		String monthKey = YearMonth.now().toString();

		when(fixedExpenseRepository.findByIdAndWorkshopId(id, OFICINA)).thenReturn(Optional.of(fe));
		when(expenseRepository.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(OFICINA, id, monthKey))
				.thenReturn(Optional.of(currentExp));
		when(waiverRepository.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(OFICINA, id, monthKey))
				.thenReturn(Optional.empty());

		FixedExpenseResponse resp = service.changeStatus(id, new FixedExpenseStatusRequest(false, true));

		verify(expenseRepository).delete(currentExp);
		assertThat(resp.active()).isFalse();
		assertThat(resp.monthStatus()).isEqualTo("PAUSED");
	}

	@Test
	@DisplayName("nao permite relancar no mes se o custo fixo estiver pausado")
	void restoreRejectsPausedFixedExpense() {
		UUID id = UUID.randomUUID();
		FixedExpense fe = sampleFixed(id, false);
		when(fixedExpenseRepository.findByIdAndWorkshopId(id, OFICINA)).thenReturn(Optional.of(fe));

		assertThatThrownBy(() -> service.restoreForMonth(id, null))
				.isInstanceOf(BusinessException.class);
		verify(expenseRepository, never()).save(any());
	}

	private FixedExpense sampleFixed(UUID id, boolean active) {
		Workshop w = new Workshop();
		w.setId(OFICINA);
		ExpenseCategory cat = new ExpenseCategory();
		cat.setId(CATEGORIA);
		cat.setName("Aluguel");
		FixedExpense fe = new FixedExpense();
		fe.setId(id);
		fe.setWorkshop(w);
		fe.setDescription("Aluguel");
		fe.setAmount(new BigDecimal("2500.00"));
		fe.setDueDay((short) 10);
		fe.setCategory(cat);
		fe.setActive(active);
		return fe;
	}
}
