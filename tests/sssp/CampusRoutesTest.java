package sssp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CampusRoutesTest {
    @Test void flatCostsAndSteepDownhillRecharges() {
        assertTrue(CampusRoutes.wattHours(100, 0, 0.6) > 0);
        assertTrue(CampusRoutes.wattHours(100, -5, 0.6) < 0);
    }

    @Test void goingUpAndBackNeverGainsEnergy() {
        for (int climb = 0; climb <= 30; climb++)
            assertTrue(CampusRoutes.wattHours(200, climb, 0.6) + CampusRoutes.wattHours(200, -climb, 0.6) > 0);
    }

    @Test void uphillIsSlower() {
        assertTrue(CampusRoutes.speed(0.05) < CampusRoutes.speed(0));
        assertEquals(CampusRoutes.TOP_SPEED, CampusRoutes.speed(-0.05), 1e-6);
    }
}