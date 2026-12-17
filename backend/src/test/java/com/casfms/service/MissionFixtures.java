package com.casfms.service;

import com.casfms.domain.Aircraft;
import com.casfms.domain.AircraftType;
import com.casfms.domain.Hardpoint;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.Munition;
import com.casfms.domain.MunitionCategory;
import com.casfms.domain.Role;
import com.casfms.domain.User;

/** Mission servis testlerinin ortak nesne üreticileri. */
final class MissionFixtures {

    static final String PLANNER_SN = "200001";
    static final String OTHER_PLANNER_SN = "200002";

    private MissionFixtures() {
    }

    /** F-16C Blok 50 verisi (docs/seed-data.md) ile aynı değerler; yalnızca birim testleri için. */
    static AircraftType f16Type(long id) {
        AircraftType type = new AircraftType();
        type.setId(id);
        type.setName("F-16C Blok 50");
        type.setEmptyWeightLb(19000);
        type.setMtowLb(42000);
        type.setInternalFuelLb(7000);
        type.setBaseFuelFlowLbPerHr(3000);
        type.setCruiseSpeedKt(450);
        return type;
    }

    static Aircraft aircraft(long id, AircraftType type) {
        Aircraft aircraft = new Aircraft();
        aircraft.setId(id);
        aircraft.setTailNumber("91-" + id);
        aircraft.setAircraftType(type);
        return aircraft;
    }

    static User user(long id, String serviceNumber, Role role, boolean active) {
        User user = new User();
        user.setId(id);
        user.setServiceNumber(serviceNumber);
        user.setFullName("Kullanıcı " + serviceNumber);
        user.setRank("Bnb.");
        user.setRole(role);
        user.setActive(active);
        return user;
    }

    static Mission mission(long id, MissionStatus status, User planner) {
        Mission mission = new Mission();
        mission.setId(id);
        mission.setName("Görev");
        mission.setStatus(status);
        mission.setPlanner(planner);
        return mission;
    }

    static Hardpoint hardpoint(long id, AircraftType type, int stationNo, double maxLoadLb) {
        Hardpoint hardpoint = new Hardpoint();
        hardpoint.setId(id);
        hardpoint.setAircraftType(type);
        hardpoint.setStationNo(stationNo);
        hardpoint.setMaxLoadLb(maxLoadLb);
        return hardpoint;
    }

    static Munition munition(long id, String name, double weightLb, double dragIndex) {
        Munition munition = new Munition();
        munition.setId(id);
        munition.setName(name);
        munition.setCategory(MunitionCategory.BOMB);
        munition.setWeightLb(weightLb);
        munition.setDragIndex(dragIndex);
        return munition;
    }
}
