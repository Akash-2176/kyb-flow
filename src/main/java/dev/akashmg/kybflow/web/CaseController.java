package dev.akashmg.kybflow.web;

import dev.akashmg.kybflow.checks.CheckOrchestrator;
import dev.akashmg.kybflow.checks.CheckType;
import dev.akashmg.kybflow.checks.KybVendor;
import dev.akashmg.kybflow.checks.VendorStats;
import dev.akashmg.kybflow.domain.CaseStatus;
import dev.akashmg.kybflow.service.CaseService;
import dev.akashmg.kybflow.service.Views.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class CaseController {

    private final CaseService service;
    private final VendorStats stats;
    private final CheckOrchestrator orchestrator;

    public CaseController(CaseService service, VendorStats stats, CheckOrchestrator orchestrator) {
        this.service = service;
        this.stats = stats;
        this.orchestrator = orchestrator;
    }

    @PostMapping("/cases")
    @ResponseStatus(HttpStatus.CREATED)
    public CaseDetail open(@Valid @RequestBody OpenCaseRequest request,
                           @RequestHeader(value = "X-Actor", defaultValue = "api") String actor) {
        return service.open(request, actor);
    }

    @GetMapping("/cases")
    public List<CaseView> list(@RequestParam(required = false) CaseStatus status) {
        return service.list(status);
    }

    @GetMapping("/cases/{id}")
    public CaseDetail get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping("/cases/{id}/decision")
    public CaseDetail decide(@PathVariable long id, @Valid @RequestBody DecisionRequest request) {
        return service.decide(id, request);
    }

    @PostMapping("/cases/{id}/rerun")
    public CaseDetail rerun(@PathVariable long id,
                            @RequestHeader(value = "X-Actor", defaultValue = "api") String actor) {
        return service.rerun(id, actor);
    }

    /** Routing order and live success rate per vendor. */
    @GetMapping("/vendors")
    public Map<String, Object> vendors() {
        Map<CheckType, List<String>> routing = Arrays.stream(CheckType.values()).collect(Collectors.toMap(
                t -> t, t -> orchestrator.route(t).stream().map(KybVendor::name).toList()));
        return Map.of("routing", routing, "stats", stats.snapshot());
    }
}
