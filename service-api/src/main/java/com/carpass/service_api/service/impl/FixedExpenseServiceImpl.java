package com.carpass.service_api.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.carpass.service_api.domain.model.Expense;
import com.carpass.service_api.domain.model.ExpenseCategory;
import com.carpass.service_api.domain.model.FixedExpense;
import com.carpass.service_api.domain.model.FixedExpenseWaiver;
import com.carpass.service_api.exception.BusinessException;
import com.carpass.service_api.exception.ResourceNotFoundException;
import com.carpass.service_api.repository.ExpenseCategoryRepository;
import com.carpass.service_api.repository.ExpenseRepository;
import com.carpass.service_api.repository.FixedExpenseRepository;
import com.carpass.service_api.repository.FixedExpenseWaiverRepository;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.CurrentUser;
import com.carpass.service_api.security.FinanceAccess;
import com.carpass.service_api.service.FixedExpenseService;
import com.carpass.service_api.web.dto.expense.FixedExpenseRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseStatusRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseSummaryResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseWaiveRequest;

/**
 * Gerenciamento e materializacao mensal de custos fixos da oficina.
 *
 * <p>
 * Custos fixos ativos entram automaticamente nas despesas do mes corrente (a
 * menos que tenham sido abonados naquele mes), mantendo o resultado do
 * financeiro sempre atualizado sem obrigar o dono a relancar contas todo mes.
 * </p>
 */
@Service
public class FixedExpenseServiceImpl implements FixedExpenseService {

	private static final Logger log = LoggerFactory.getLogger(FixedExpenseServiceImpl.class);
	private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
	private static final ConcurrentHashMap<UUID, Object> SYNC_LOCKS = new ConcurrentHashMap<>();

	private final FixedExpenseRepository fixedExpenseRepository;
	private final FixedExpenseWaiverRepository waiverRepository;
	private final ExpenseRepository expenseRepository;
	private final ExpenseCategoryRepository categoryRepository;
	private final WorkshopRepository workshopRepository;
	private final UserRepository userRepository;
	private final FinanceAccess financeAccess;
	private final CurrentUser currentUser;

	public FixedExpenseServiceImpl(
			FixedExpenseRepository fixedExpenseRepository,
			FixedExpenseWaiverRepository waiverRepository,
			ExpenseRepository expenseRepository,
			ExpenseCategoryRepository categoryRepository,
			WorkshopRepository workshopRepository,
			UserRepository userRepository,
			FinanceAccess financeAccess,
			CurrentUser currentUser) {
		this.fixedExpenseRepository = fixedExpenseRepository;
		this.waiverRepository = waiverRepository;
		this.expenseRepository = expenseRepository;
		this.categoryRepository = categoryRepository;
		this.workshopRepository = workshopRepository;
		this.userRepository = userRepository;
		this.financeAccess = financeAccess;
		this.currentUser = currentUser;
	}

	@Override
	@Transactional
	public void ensureCurrentMonthSynced(UUID workshopId) {
		if (workshopId == null) {
			return;
		}
		Object lock = SYNC_LOCKS.computeIfAbsent(workshopId, k -> new Object());
		synchronized (lock) {
			YearMonth current = YearMonth.now();
			String monthKey = current.toString();

			List<FixedExpense> actives = fixedExpenseRepository
					.findByWorkshopIdAndActiveTrueOrderByDueDayAscDescriptionAsc(workshopId);
			if (actives.isEmpty()) {
				return;
			}

			Map<UUID, Expense> launchedByFixedId = indexLaunched(workshopId, monthKey);
			Map<UUID, FixedExpenseWaiver> waivedByFixedId = indexWaived(workshopId, monthKey);

			for (FixedExpense fe : actives) {
				if (!launchedByFixedId.containsKey(fe.getId()) && !waivedByFixedId.containsKey(fe.getId())) {
					materializeSingle(fe, current);
				}
			}
		}
	}

	@Override
	@Transactional
	public FixedExpenseSummaryResponse listOverview(String monthParam) {
		financeAccess.requireView();
		UUID workshopId = currentUser.requireWorkshopId();
		YearMonth target = parseMonth(monthParam);
		if (target.equals(YearMonth.now())) {
			ensureCurrentMonthSynced(workshopId);
		}

		String monthKey = target.toString();
		List<FixedExpense> all = fixedExpenseRepository
				.findByWorkshopIdOrderByActiveDescDueDayAscDescriptionAsc(workshopId);
		Map<UUID, Expense> launched = indexLaunched(workshopId, monthKey);
		Map<UUID, FixedExpenseWaiver> waived = indexWaived(workshopId, monthKey);

		List<FixedExpenseResponse> items = all.stream()
				.map(fe -> FixedExpenseResponse.from(fe, launched.get(fe.getId()), waived.get(fe.getId())))
				.toList();

		BigDecimal activeTotal = all.stream()
				.filter(FixedExpense::isActive)
				.map(FixedExpense::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal launchedTotal = launched.values().stream()
				.map(Expense::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		long launchedCount = items.stream().filter(i -> "LAUNCHED".equals(i.monthStatus())).count();
		long waivedCount = items.stream().filter(i -> "WAIVED".equals(i.monthStatus())).count();
		long pausedCount = all.stream().filter(fe -> !fe.isActive()).count();

		return new FixedExpenseSummaryResponse(monthKey, formatMonthLabel(target), activeTotal, launchedTotal,
				launchedCount, waivedCount, pausedCount, items);
	}

	@Override
	@Transactional(readOnly = true)
	public FixedExpenseResponse findById(UUID id) {
		financeAccess.requireView();
		FixedExpense fe = load(id);
		String monthKey = YearMonth.now().toString();
		UUID workshopId = currentUser.requireWorkshopId();
		Expense monthExpense = expenseRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);
		FixedExpenseWaiver waiver = waiverRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);
		return FixedExpenseResponse.from(fe, monthExpense, waiver);
	}

	@Override
	@Transactional
	public FixedExpenseResponse create(FixedExpenseRequest request) {
		financeAccess.requireManage();
		UUID workshopId = currentUser.requireWorkshopId();

		FixedExpense fe = new FixedExpense();
		fe.setWorkshop(workshopRepository.getReferenceById(workshopId));
		fe.setCreatedBy(userRepository.getReferenceById(currentUser.requireId()));
		fe.setActive(true);
		apply(request, fe, workshopId);
		fixedExpenseRepository.save(fe);

		YearMonth current = YearMonth.now();
		String monthKey = current.toString();
		Expense monthExpense = null;
		FixedExpenseWaiver waiver = null;

		if (Boolean.FALSE.equals(request.launchCurrentMonth())) {
			waiver = createWaiver(fe, monthKey, "Configurado para iniciar a partir do proximo mes");
		} else {
			monthExpense = materializeSingle(fe, current);
		}

		log.info("Custo fixo criado: id={} oficina={} valor={}", fe.getId(), workshopId, fe.getAmount());
		return FixedExpenseResponse.from(fe, monthExpense, waiver);
	}

	@Override
	@Transactional
	public FixedExpenseResponse update(UUID id, FixedExpenseRequest request) {
		financeAccess.requireManage();
		UUID workshopId = currentUser.requireWorkshopId();
		FixedExpense fe = load(id);
		apply(request, fe, workshopId);
		fixedExpenseRepository.save(fe);

		YearMonth current = YearMonth.now();
		String monthKey = current.toString();
		Expense monthExpense = expenseRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);

		if (monthExpense != null && !Boolean.FALSE.equals(request.updateCurrentMonth())) {
			monthExpense.setDescription(fe.getDescription());
			monthExpense.setAmount(fe.getAmount());
			monthExpense.setCategory(fe.getCategory());
			monthExpense.setNotes(fe.getNotes());
			monthExpense.setExpenseDate(computeExpenseDate(current, fe.getDueDay()));
			expenseRepository.save(monthExpense);
		}

		FixedExpenseWaiver waiver = waiverRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);

		log.info("Custo fixo atualizado: id={} usuario={}", id, currentUser.requireId());
		return FixedExpenseResponse.from(fe, monthExpense, waiver);
	}

	@Override
	@Transactional
	public FixedExpenseResponse changeStatus(UUID id, FixedExpenseStatusRequest request) {
		financeAccess.requireManage();
		UUID workshopId = currentUser.requireWorkshopId();
		FixedExpense fe = load(id);
		boolean active = Boolean.TRUE.equals(request.active());
		fe.setActive(active);
		fixedExpenseRepository.save(fe);

		YearMonth current = YearMonth.now();
		String monthKey = current.toString();
		Expense monthExpense = expenseRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);
		FixedExpenseWaiver waiver = waiverRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);

		if (!active && Boolean.TRUE.equals(request.removeCurrentMonth()) && monthExpense != null) {
			expenseRepository.delete(monthExpense);
			monthExpense = null;
		} else if (active && monthExpense == null && waiver == null) {
			monthExpense = materializeSingle(fe, current);
		}

		log.info("Custo fixo {}: id={} removeMesAtual={}", active ? "reativado" : "pausado", id,
				Boolean.TRUE.equals(request.removeCurrentMonth()));
		return FixedExpenseResponse.from(fe, monthExpense, waiver);
	}

	@Override
	@Transactional
	public FixedExpenseResponse waiveForMonth(UUID id, FixedExpenseWaiveRequest request) {
		financeAccess.requireManage();
		UUID workshopId = currentUser.requireWorkshopId();
		FixedExpense fe = load(id);
		YearMonth target = parseMonth(request == null ? null : request.month());
		String monthKey = target.toString();

		expenseRepository.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.ifPresent(expenseRepository::delete);

		FixedExpenseWaiver waiver = waiverRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElse(null);

		if (waiver == null) {
			waiver = createWaiver(fe, monthKey, request == null ? null : request.reason());
		} else if (request != null && request.reason() != null) {
			waiver.setReason(blankToNull(request.reason()));
			waiver = waiverRepository.save(waiver);
		}

		log.info("Custo fixo abonado: id={} mes={}", id, monthKey);
		return FixedExpenseResponse.from(fe, null, waiver);
	}

	@Override
	@Transactional
	public FixedExpenseResponse restoreForMonth(UUID id, String monthParam) {
		financeAccess.requireManage();
		UUID workshopId = currentUser.requireWorkshopId();
		FixedExpense fe = load(id);
		if (!fe.isActive()) {
			throw new BusinessException("Reative este custo fixo antes de relanca-lo no mes.");
		}

		YearMonth target = parseMonth(monthParam);
		if (target.isAfter(YearMonth.now())) {
			throw new BusinessException("Nao e possivel lancar um custo em mes futuro.");
		}

		String monthKey = target.toString();
		waiverRepository.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.ifPresent(waiverRepository::delete);

		Expense monthExpense = expenseRepository
				.findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(workshopId, id, monthKey)
				.orElseGet(() -> materializeSingle(fe, target));

		log.info("Custo fixo relancado no mes: id={} mes={}", id, monthKey);
		return FixedExpenseResponse.from(fe, monthExpense, null);
	}

	@Override
	@Transactional
	public void delete(UUID id) {
		financeAccess.requireManage();
		FixedExpense fe = load(id);
		expenseRepository.detachFixedExpense(id);
		waiverRepository.deleteByFixedExpenseId(id);
		fixedExpenseRepository.delete(fe);
		log.info("Custo fixo removido: id={} oficina={}", id, currentUser.requireWorkshopId());
	}

	// ------------------------------------------------------------ apoio
	private FixedExpense load(UUID id) {
		return fixedExpenseRepository.findByIdAndWorkshopId(id, currentUser.requireWorkshopId())
				.orElseThrow(() -> ResourceNotFoundException.of("Custo fixo"));
	}

	private void apply(FixedExpenseRequest request, FixedExpense fe, UUID workshopId) {
		ExpenseCategory category = categoryRepository.findByIdAndWorkshopId(request.categoryId(), workshopId)
				.orElseThrow(() -> ResourceNotFoundException.of("Categoria de despesa"));
		fe.setDescription(request.description().trim());
		fe.setAmount(request.amount());
		fe.setDueDay(request.dueDay().shortValue());
		fe.setCategory(category);
		fe.setNotes(blankToNull(request.notes()));
	}

	private Expense materializeSingle(FixedExpense fe, YearMonth month) {
		Expense expense = new Expense();
		expense.setWorkshop(fe.getWorkshop());
		expense.setFixedExpense(fe);
		expense.setCompetenceMonth(month.toString());
		expense.setDescription(fe.getDescription());
		expense.setAmount(fe.getAmount());
		expense.setExpenseDate(computeExpenseDate(month, fe.getDueDay()));
		expense.setCategory(fe.getCategory());
		expense.setNotes(fe.getNotes());
		expense.setCreatedBy(fe.getCreatedBy());
		return expenseRepository.save(expense);
	}

	private FixedExpenseWaiver createWaiver(FixedExpense fe, String monthKey, String reason) {
		FixedExpenseWaiver waiver = new FixedExpenseWaiver();
		waiver.setWorkshop(fe.getWorkshop());
		waiver.setFixedExpense(fe);
		waiver.setCompetenceMonth(monthKey);
		waiver.setReason(blankToNull(reason));
		waiver.setCreatedBy(userRepository.getReferenceById(currentUser.requireId()));
		return waiverRepository.save(waiver);
	}

	private Map<UUID, Expense> indexLaunched(UUID workshopId, String monthKey) {
		Map<UUID, Expense> map = new HashMap<>();
		for (Expense e : expenseRepository.findByWorkshopIdAndCompetenceMonthAndFixedExpenseIsNotNull(workshopId,
				monthKey)) {
			if (e.getFixedExpense() != null) {
				map.put(e.getFixedExpense().getId(), e);
			}
		}
		return map;
	}

	private Map<UUID, FixedExpenseWaiver> indexWaived(UUID workshopId, String monthKey) {
		Map<UUID, FixedExpenseWaiver> map = new HashMap<>();
		for (FixedExpenseWaiver w : waiverRepository.findByWorkshopIdAndCompetenceMonth(workshopId, monthKey)) {
			map.put(w.getFixedExpense().getId(), w);
		}
		return map;
	}

	private LocalDate computeExpenseDate(YearMonth month, short dueDay) {
		int clampedDay = Math.min(Math.max(dueDay, 1), month.lengthOfMonth());
		LocalDate candidate = month.atDay(clampedDay);
		LocalDate today = LocalDate.now();
		return candidate.isAfter(today) ? today : candidate;
	}

	private YearMonth parseMonth(String raw) {
		if (raw == null || raw.isBlank()) {
			return YearMonth.now();
		}
		try {
			return YearMonth.parse(raw.trim());
		} catch (Exception e) {
			throw new BusinessException("Mes de competencia invalido.");
		}
	}

	private String formatMonthLabel(YearMonth month) {
		String name = month.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
		String cap = Character.toUpperCase(name.charAt(0)) + name.substring(1);
		return cap + " de " + month.getYear();
	}

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
