package dbp.parking.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@Controller
public class ParkingWebController {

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
            @RequestParam(required = false, defaultValue = "ALL") String regionCode,
            @RequestParam(required = false, defaultValue = "N") String evNeed,
            @RequestParam(required = false, defaultValue = "status") String mode,
            Model model) {

        // 1) 지역 드롭다운 목록 (더미 데이터)
        var regions = List.of(
                Map.of("code", "BUSAN_JIN", "name", "부산진구"),
                Map.of("code", "SASANG", "name", "사상구"),
                Map.of("code", "HAEUNDAE", "name", "해운대구")
        );

        // 2) 조회 또는 추천 결과 목록 (TODO: 조장님 DAO/프로시저 결과로 교체)
        var parkingList = List.of(
                Map.of(
                        "parkingName", "동의대 앞 공영주차장",
                        "totalSpaces", 50,
                        "currentCount", 15,
                        "remainSpaces", 35,
                        "congestionRate", 30.0,
                        "evAvailable", "가능"
                ),
                Map.of(
                        "parkingName", "서면 제1 공영주차장",
                        "totalSpaces", 40,
                        "currentCount", 32,
                        "remainSpaces", 8,
                        "congestionRate", 80.0,
                        "evAvailable", "불가"
                )
        );

        if ("recommend".equals(mode) && "Y".equals(evNeed)) {
            parkingList = parkingList.stream()
                    .filter(p -> !"불가".equals(p.get("evAvailable")))
                    .toList();
        }

        model.addAttribute("regions", regions);
        model.addAttribute("selectedRegion", regionCode);
        model.addAttribute("evNeed", evNeed);
        model.addAttribute("mode", mode);
        model.addAttribute("parkingList", parkingList);

        return "parking-status";
    }

    // ==========================================
    // 화면 2: 차량 입 · 출차
    // ==========================================
    @GetMapping("/inout")
    public String inoutPage(Model model) {
        loadInoutCommonData(model);
        return "entry-exit";
    }

    // 입차 처리
    @PostMapping("/inout/entry")
    public String processEntry(
            @RequestParam String carNumber,
            @RequestParam String carType,
            @RequestParam String parkingId,
            @RequestParam(defaultValue = "N") String useCharger,
            Model model) {

        loadInoutCommonData(model);

        // TODO: 조장님 입차 INSERT 호출 및 예외(만차/중복입차) 처리
        if ("FULL".equals(parkingId)) {
            model.addAttribute("errorMessage", "오류: 해당 주차장은 만차이므로 입차할 수 없습니다.");
        } else {
            model.addAttribute("entryResult", Map.of(
                    "message", carNumber + " (" + carType + ") 입차 처리가 완료되었습니다. (충전구역: " + useCharger + ")",
                    "currentCount", 16
            ));
        }
        return "entry-exit";
    }

    // 출차 처리
    @PostMapping("/inout/exit")
    public String processExit(
            @RequestParam Long usageId,
            Model model) {

        loadInoutCommonData(model);

        // TODO: 조장님 출차 UPDATE 호출 후 체류시간/요금 재조회
        model.addAttribute("exitResult", Map.of(
                "stayMinutes", 45,
                "fee", 2000,
                "currentCount", 15
        ));
        return "entry-exit";
    }

    private void loadInoutCommonData(Model model) {
        model.addAttribute("parkings", List.of(
                Map.of("id", "P001", "name", "동의대 앞 공영주차장 (여유)"),
                Map.of("id", "FULL", "name", "서면 제1 공영주차장 (만차 테스트용)")
        ));
        model.addAttribute("activeCars", List.of(
                Map.of("usageId", 101L, "label", "12가3456 - 동의대 앞 공영주차장 (입차: 13:10)"),
                Map.of("usageId", 102L, "label", "34나7890 - 서면 제1 공영주차장 (입차: 13:40)")
        ));
    }

    // ==========================================
    // 화면 3: 관리자 통계 · 알림
    // ==========================================
    @GetMapping("/admin")
    public String adminPage(
            @RequestParam(required = false, defaultValue = "2026-12-01") String startDate,
            @RequestParam(required = false, defaultValue = "2026-12-09") String endDate,
            @RequestParam(required = false, defaultValue = "false") boolean runCheck,
            Model model) {

        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("usageStats", List.of(
                Map.of("parkingName", "동의대 앞 공영주차장", "entryCount", 42, "avgStayMinutes", 55.5),
                Map.of("parkingName", "서면 제1 공영주차장", "entryCount", 88, "avgStayMinutes", 72.0)
        ));

        model.addAttribute("runCheck", runCheck);
        if (runCheck) {
            model.addAttribute("mismatchList", List.of(
                    Map.of("parkingName", "사상역 환승주차장", "dbCount", 20, "actualCount", 19)
            ));
        }

        model.addAttribute("alertList", List.of(
                Map.of("alertTime", "2026-12-09 14:20", "parkingName", "서면 제1 공영주차장", "congestionRate", 80.0, "message", "혼잡도 80% 이상 도달 경고"),
                Map.of("alertTime", "2026-12-08 18:05", "parkingName", "해운대 해변주차장", "congestionRate", 85.0, "message", "혼잡도 80% 이상 도달 경고")
        ));

        return "admin";
    }
}