package com.xian.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xian.library.common.BusinessException;
import com.xian.library.config.CacheService;
import com.xian.library.dto.AreaUpdateRequest;
import com.xian.library.entity.Area;
import com.xian.library.entity.AreaOpenRule;
import com.xian.library.entity.Facility;
import com.xian.library.entity.Floor;
import com.xian.library.entity.Shelf;
import com.xian.library.mapper.AreaMapper;
import com.xian.library.mapper.AreaOpenRuleMapper;
import com.xian.library.mapper.FacilityMapper;
import com.xian.library.mapper.FloorMapper;
import com.xian.library.mapper.ShelfMapper;
import com.xian.library.vo.AreaGuideVO;
import com.xian.library.vo.FacilityVO;
import com.xian.library.vo.FloorGuideVO;
import com.xian.library.vo.FloorVO;
import com.xian.library.vo.PlaceVO;
import com.xian.library.vo.RuleVO;
import com.xian.library.vo.ShelfVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class GuideService {

    private final FloorMapper floorMapper;
    private final AreaMapper areaMapper;
    private final AreaOpenRuleMapper ruleMapper;
    private final ShelfMapper shelfMapper;
    private final FacilityMapper facilityMapper;
    private final CacheService cacheService;

    public GuideService(FloorMapper floorMapper,
                        AreaMapper areaMapper,
                        AreaOpenRuleMapper ruleMapper,
                        ShelfMapper shelfMapper,
                        FacilityMapper facilityMapper,
                        CacheService cacheService) {
        this.floorMapper = floorMapper;
        this.areaMapper = areaMapper;
        this.ruleMapper = ruleMapper;
        this.shelfMapper = shelfMapper;
        this.facilityMapper = facilityMapper;
        this.cacheService = cacheService;
    }

    public List<FloorVO> floors() {
        return floorMapper.selectList(new LambdaQueryWrapper<Floor>().orderByAsc(Floor::getId))
                .stream()
                .map(this::toFloorVO)
                .toList();
    }

    /**
     * 楼层导览：区域、开放规则、书架和设施一次返回。开启缓存时缓存 10 分钟。
     */
    public FloorGuideVO guide(Long floorId, String role) {
        String effectiveRole = "LIBRARIAN".equals(role) ? "LIBRARIAN" : "READER";
        String cacheKey = "guide:floor:" + floorId + ":" + effectiveRole;
        Optional<FloorGuideVO> cached = cacheService.get(cacheKey, FloorGuideVO.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        Floor floor = floorMapper.selectById(floorId);
        if (floor == null) {
            throw new BusinessException(404, "楼层不存在");
        }
        List<Area> areas = areaMapper.selectList(new LambdaQueryWrapper<Area>()
                .eq(Area::getFloorId, floorId)
                .orderByAsc(Area::getId));
        List<Long> areaIds = areas.stream().map(Area::getId).toList();

        Map<Long, List<AreaOpenRule>> rulesByArea = areaIds.isEmpty()
                ? Map.of()
                : ruleMapper.selectList(new LambdaQueryWrapper<AreaOpenRule>()
                        .in(AreaOpenRule::getAreaId, areaIds)
                        .orderByAsc(AreaOpenRule::getStartTime))
                .stream()
                .collect(Collectors.groupingBy(AreaOpenRule::getAreaId, LinkedHashMap::new, Collectors.toList()));

        Map<Long, List<Shelf>> shelvesByArea = areaIds.isEmpty()
                ? Map.of()
                : shelfMapper.selectList(new LambdaQueryWrapper<Shelf>()
                        .in(Shelf::getAreaId, areaIds)
                        .orderByAsc(Shelf::getId))
                .stream()
                .collect(Collectors.groupingBy(Shelf::getAreaId, LinkedHashMap::new, Collectors.toList()));

        Map<Long, List<Facility>> facilitiesByArea = areaIds.isEmpty()
                ? Map.of()
                : facilityMapper.selectList(new LambdaQueryWrapper<Facility>()
                        .in(Facility::getAreaId, areaIds)
                        .orderByAsc(Facility::getId))
                .stream()
                .collect(Collectors.groupingBy(Facility::getAreaId, LinkedHashMap::new, Collectors.toList()));

        LocalDateTime now = LocalDateTime.now();
        List<AreaGuideVO> areaVOs = new ArrayList<>();
        for (Area area : areas) {
            List<AreaOpenRule> rules = rulesByArea.getOrDefault(area.getId(), List.of());
            AreaGuideVO vo = new AreaGuideVO();
            vo.setId(area.getId());
            vo.setFloorId(area.getFloorId());
            vo.setName(area.getName());
            vo.setKind(area.getKind());
            vo.setPolygon(area.getPolygon());
            vo.setStatus(area.getStatus());
            vo.setRules(rules.stream().map(this::toRuleVO).toList());
            vo.setShelves(shelvesByArea.getOrDefault(area.getId(), List.of())
                    .stream().map(this::toShelfVO).toList());
            vo.setFacilities(facilitiesByArea.getOrDefault(area.getId(), List.of())
                    .stream().map(this::toFacilityVO).toList());
            applyOpenState(vo, area, rules, effectiveRole, now);
            areaVOs.add(vo);
        }

        FloorGuideVO result = new FloorGuideVO();
        result.setFloor(toFloorVO(floor));
        result.setAreas(areaVOs);
        cacheService.put(cacheKey, result, Duration.ofMinutes(10));
        return result;
    }

    /**
     * 场所与设施搜索：合并区域和设施两类结果，支持“打印”“自习”等关键词与楼层筛选。
     */
    public List<PlaceVO> places(String keyword, Long floorId) {
        String kw = keyword == null ? "" : keyword.trim();
        Map<Long, Floor> floorMap = floorMapper.selectList(null).stream()
                .collect(Collectors.toMap(Floor::getId, floor -> floor));
        List<Area> areas = areaMapper.selectList(new LambdaQueryWrapper<Area>()
                .eq(floorId != null, Area::getFloorId, floorId)
                .orderByAsc(Area::getId));
        List<PlaceVO> result = new ArrayList<>();
        for (Area area : areas) {
            if (matches(kw, area.getName(), area.getKind(), kindLabel(area.getKind()))) {
                result.add(toAreaPlace(area, floorMap.get(area.getFloorId())));
            }
        }

        List<Long> areaIds = areas.stream().map(Area::getId).toList();
        if (!areaIds.isEmpty()) {
            Map<Long, Area> areaMap = areas.stream()
                    .collect(Collectors.toMap(Area::getId, area -> area));
            List<Facility> facilities = facilityMapper.selectList(new LambdaQueryWrapper<Facility>()
                    .in(Facility::getAreaId, areaIds)
                    .orderByAsc(Facility::getId));
            for (Facility facility : facilities) {
                if (matches(kw, facility.getName(), facility.getType(), typeLabel(facility.getType()))) {
                    result.add(toFacilityPlace(facility, areaMap.get(facility.getAreaId()), floorMap));
                }
            }
        }
        return result;
    }

    public List<PlaceVO> areaOptions() {
        return places(null, null).stream()
                .filter(place -> "AREA".equals(place.getType()))
                .toList();
    }

    public PlaceVO updateArea(Long id, AreaUpdateRequest request) {
        Area area = areaMapper.selectById(id);
        if (area == null) {
            throw new BusinessException(404, "区域不存在");
        }
        if (StringUtils.hasText(request.getName())) {
            area.setName(request.getName().trim());
        }
        if (StringUtils.hasText(request.getKind())) {
            area.setKind(request.getKind());
        }
        if (request.getPolygon() != null) {
            area.setPolygon(request.getPolygon());
        }
        if (StringUtils.hasText(request.getStatus())) {
            area.setStatus(request.getStatus());
        }
        areaMapper.updateById(area);
        evictGuide(area.getFloorId());
        return toAreaPlace(area, floorMapper.selectById(area.getFloorId()));
    }

    private void evictGuide(Long floorId) {
        cacheService.evict("guide:floor:" + floorId + ":READER");
        cacheService.evict("guide:floor:" + floorId + ":LIBRARIAN");
    }

    private void applyOpenState(AreaGuideVO vo, Area area, List<AreaOpenRule> rules, String role, LocalDateTime now) {
        if ("CLOSED".equalsIgnoreCase(area.getStatus())) {
            vo.setOpenState("CLOSED");
            vo.setOpenReason("区域临时关闭");
            return;
        }
        if (rules.isEmpty()) {
            vo.setOpenState("OPEN");
            vo.setOpenReason("全天开放");
            return;
        }

        int weekday = now.getDayOfWeek().getValue();
        LocalTime time = now.toLocalTime();
        boolean blockedByRole = false;

        for (AreaOpenRule rule : rules) {
            if (rule.getWeekday() != null && rule.getWeekday() != 0 && rule.getWeekday() != weekday) {
                continue;
            }
            if (!roleAllowed(rule.getAccessRole(), role)) {
                blockedByRole = true;
                continue;
            }
            LocalTime start = rule.getStartTime();
            LocalTime end = rule.getEndTime();
            if (start == null || end == null) {
                continue;
            }
            boolean inRange = end.isBefore(start)
                    ? (!time.isBefore(start) || !time.isAfter(end))
                    : (!time.isBefore(start) && !time.isAfter(end));
            if (inRange) {
                vo.setOpenState("OPEN");
                vo.setOpenReason("开放时段 " + clock(start) + " - " + clock(end));
                return;
            }
        }

        if (blockedByRole) {
            vo.setOpenState("RESTRICTED");
            vo.setOpenReason("当前时段仅限馆员或指定身份使用");
        } else {
            vo.setOpenState("CLOSED");
            vo.setOpenReason("当前不在开放时段");
        }
    }

    private boolean roleAllowed(String accessRole, String role) {
        if ("LIBRARIAN".equals(role)) {
            return true;
        }
        return accessRole == null || "ALL".equals(accessRole) || "READER".equals(accessRole);
    }

    private String clock(LocalTime time) {
        return String.format("%02d:%02d", time.getHour(), time.getMinute());
    }

    private boolean matches(String keyword, String... values) {
        if (keyword.isEmpty()) {
            return true;
        }
        String lower = keyword.toLowerCase();
        for (String value : values) {
            if (value != null && value.toLowerCase().contains(lower)) {
                return true;
            }
        }
        return false;
    }

    private FloorVO toFloorVO(Floor floor) {
        FloorVO vo = new FloorVO();
        vo.setId(floor.getId());
        vo.setName(floor.getName());
        vo.setMapPath(floor.getMapPath());
        return vo;
    }

    private RuleVO toRuleVO(AreaOpenRule rule) {
        RuleVO vo = new RuleVO();
        vo.setId(rule.getId());
        vo.setWeekday(rule.getWeekday());
        vo.setStartTime(rule.getStartTime());
        vo.setEndTime(rule.getEndTime());
        vo.setAccessRole(rule.getAccessRole());
        return vo;
    }

    private ShelfVO toShelfVO(Shelf shelf) {
        ShelfVO vo = new ShelfVO();
        vo.setId(shelf.getId());
        vo.setAreaId(shelf.getAreaId());
        vo.setCode(shelf.getCode());
        vo.setX(shelf.getX());
        vo.setY(shelf.getY());
        return vo;
    }

    private FacilityVO toFacilityVO(Facility facility) {
        FacilityVO vo = new FacilityVO();
        vo.setId(facility.getId());
        vo.setAreaId(facility.getAreaId());
        vo.setName(facility.getName());
        vo.setType(facility.getType());
        vo.setX(facility.getX());
        vo.setY(facility.getY());
        vo.setStatus(facility.getStatus());
        return vo;
    }

    private PlaceVO toAreaPlace(Area area, Floor floor) {
        PlaceVO vo = new PlaceVO();
        vo.setType("AREA");
        vo.setId(area.getId());
        vo.setName(area.getName());
        vo.setKind(area.getKind());
        vo.setFloorId(area.getFloorId());
        vo.setFloorName(floor == null ? null : floor.getName());
        vo.setAreaId(area.getId());
        vo.setAreaName(area.getName());
        vo.setStatus(area.getStatus());
        vo.setDescription(kindLabel(area.getKind()));
        return vo;
    }

    private PlaceVO toFacilityPlace(Facility facility, Area area, Map<Long, Floor> floorMap) {
        PlaceVO vo = new PlaceVO();
        vo.setType("FACILITY");
        vo.setId(facility.getId());
        vo.setName(facility.getName());
        vo.setKind(facility.getType());
        vo.setAreaId(facility.getAreaId());
        vo.setAreaName(area == null ? null : area.getName());
        vo.setFloorId(area == null ? null : area.getFloorId());
        vo.setFloorName(area == null ? null : floorMap.get(area.getFloorId()) == null
                ? null : floorMap.get(area.getFloorId()).getName());
        vo.setStatus(facility.getStatus());
        vo.setDescription(typeLabel(facility.getType()));
        vo.setX(facility.getX());
        vo.setY(facility.getY());
        return vo;
    }

    private String kindLabel(String kind) {
        if (kind == null) {
            return "区域";
        }
        return switch (kind) {
            case "READING_ROOM" -> "阅览区";
            case "SEMINAR" -> "研讨室";
            case "SERVICE" -> "服务台";
            case "PRINT" -> "打印区";
            case "EXHIBITION" -> "展览区";
            case "CORRIDOR" -> "走廊";
            default -> kind;
        };
    }

    private String typeLabel(String type) {
        if (type == null) {
            return "设施";
        }
        return switch (type) {
            case "PRINTER" -> "打印机";
            case "WATER" -> "饮水机";
            case "SERVICE" -> "服务台";
            case "POWER" -> "电源插座";
            case "SELF_SERVICE" -> "自助设备";
            default -> type;
        };
    }
}
