package dbp.parking.controller;

import dbp.parking.service.ParkingProcedureService;
import dbp.parking.service.ParkingService;
import dbp.parking.service.VehicleService;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import dbp.parking.service.ParkingAlertService;

@Controller
public class ParkingWebController {

    private final ParkingService parkingService;
    private final ParkingProcedureService procedureService;

    private final VehicleService vehicleService;
    private final ParkingAlertService alertService;

    public ParkingWebController(ParkingService parkingService, ParkingProcedureService procedureService,
                                VehicleService vehicleService, ParkingAlertService alertService) {
        this.alertService = alertService;
        this.vehicleService = vehicleService;
        this.parkingService = parkingService;
        this.procedureService = procedureService;
    }

    // 기본 접속 시 화면 1(조회·추천)로 이동
    @GetMapping("/")
    public String home() {
        return "redirect:/parking";
    }

    // ==========================================
    // 화면 1: 주차장 조회 · 추천
    // ==========================================
    @GetMapping("/parking")
    public String parkingPage(
            @RequestParam(required = false, defaultValue = "") String regionCode,
            @RequestParam(required = false, defaultValue = "N") String evNeed,
            @RequestParam(required = false, defaultValue = "status") String mode,
            Model model) {

        model.addAttribute("selectedRegion", regionCode);
        model.addAttribute("evNeed", evNeed);
        model.addAttribute("mode", mode);
        model.addAttribute("parkingList", List.of());
        try {
            model.addAttribute("regions", parkingService.findRegions());
            if (!regionCode.isBlank()) {
                if ("recommend".equals(mode)) {
                    model.addAttribute("parkingList", procedureService.recommend(regionCode, "Y".equals(evNeed)));
                } else {
                    model.addAttribute("parkingList", parkingService.findByRegion(regionCode));
                }
            }
        } catch (DataAccessException ex) {
            model.addAttribute("errorMessage", "주차장 정보를 불러오지 못했습니다. 잠시 후 다시 조회해 주세요.");
        }
        return "parking-status";
    }

    // ==========================================
    // 화면 2: 차량 입 · 출차
    // ==========================================
    @GetMapping("/inout")
    public String inoutPage(Model model) {
        try {
            model.addAttribute("parkings", vehicleService.findParkings());
            model.addAttribute("activeCars", vehicleService.activeVisits());
        } catch (DataAccessException ex) {
            model.addAttribute("listError", "주차장 또는 주차 중인 차량 목록을 불러오지 못했습니다.");
        }
        return "entry-exit";
    }

    @PostMapping("/inout/entry")
    public String processEntry(@RequestParam String carNumber, @RequestParam String carType,
                               @RequestParam String parkingId, @RequestParam(defaultValue = "N") String useCharger,
                               RedirectAttributes result) {
        try {
            result.addFlashAttribute("entryResult", vehicleService.enter(carNumber, carType, parkingId,
                    "Y".equals(useCharger)));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            result.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (DataAccessException ex) {
            result.addFlashAttribute("errorMessage", "입차 처리 중 오류가 발생했습니다. 주차 중인 차량 목록을 확인해 주세요.");
        }
        return "redirect:/inout";
    }

    @PostMapping("/inout/exit")
    public String processExit(@RequestParam long usageId, RedirectAttributes result) {
        try {
            result.addFlashAttribute("exitResult", vehicleService.exit(usageId));
        } catch (IllegalStateException ex) {
            result.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (DataAccessException ex) {
            result.addFlashAttribute("errorMessage", "출차 처리 중 오류가 발생했습니다. 주차 중인 차량 목록을 확인해 주세요.");
        }
        return "redirect:/inout";
    }

    // ==========================================
    // 화면 3: 관리자 통계 · 알림
    // ==========================================
    @GetMapping("/admin")
    public String adminPage(@RequestParam(required = false) String startDate,
                            @RequestParam(required = false) String endDate,
                            @RequestParam(defaultValue = "false") boolean runCheck, Model model) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        String start = startDate == null ? today.withDayOfMonth(1).toString() : startDate;
        String end = endDate == null ? today.toString() : endDate;
        model.addAttribute("startDate", start);
        model.addAttribute("endDate", end);
        model.addAttribute("runCheck", runCheck);
        try {
            model.addAttribute("usageStats", procedureService.usageStats(LocalDate.parse(start), LocalDate.parse(end)));
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            model.addAttribute("statsError", "통계 조회 기간을 확인해 주세요.");
        } catch (DataAccessException ex) {
            model.addAttribute("statsError", "이용 통계를 조회하지 못했습니다.");
        }
        if (runCheck) {
            try {
                model.addAttribute("mismatchList", procedureService.checkCounts());
            } catch (DataAccessException ex) {
                model.addAttribute("checkError", "주차 대수 점검을 완료하지 못했습니다.");
            }
        }
        try {
            model.addAttribute("alertList", alertService.history());
        } catch (DataAccessException ex) {
            model.addAttribute("alertError", "혼잡 경고 이력을 조회하지 못했습니다.");
        }
        return "admin";
    }
}
