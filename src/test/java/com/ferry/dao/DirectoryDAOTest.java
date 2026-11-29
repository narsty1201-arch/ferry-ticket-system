package com.ferry.dao;

import com.ferry.entity.Route;
import com.ferry.entity.Ship;
import com.ferry.util.DBUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class DirectoryDAOTest {
    private static final AtomicLong SEQUENCE = new AtomicLong();

    private final RouteDAO routeDAO = new RouteDAO();
    private final ShipDAO shipDAO = new ShipDAO();
    private String tag;

    @Before
    public void setUp() {
        tag = "DD" + Long.toString(System.currentTimeMillis(), 36)
                + SEQUENCE.incrementAndGet();
    }

    @After
    public void tearDown() throws Exception {
        try (Connection conn = DBUtil.getConnection()) {
            execute(conn, "DELETE FROM ship_seat WHERE ship_id IN "
                    + "(SELECT id FROM ship WHERE ship_name LIKE ?)", tag + "%");
            execute(conn, "DELETE FROM ship WHERE ship_name LIKE ?", tag + "%");
            execute(conn, "DELETE FROM route WHERE route_name LIKE ?", tag + "%");
        }
    }

    @Test
    public void routeDirectorySupportsSearchPagingAndStatus() throws Exception {
        try (Connection conn = DBUtil.getConnection()) {
            insertRoute(conn, tag + "-北线", "北港", "东港");
            insertRoute(conn, tag + "-南线", "南港", "西港");
            insertRoute(conn, tag + "-北环", "北港", "西港");
        }

        assertEquals(3, routeDAO.countForAdmin(tag));
        assertEquals(0, routeDAO.countForAdmin(tag + "-不存在"));
        List<Route> first = routeDAO.findForAdmin(tag, 1, 2);
        List<Route> second = routeDAO.findForAdmin(tag, 2, 2);
        assertEquals(2, first.size());
        assertEquals(1, second.size());
        assertEquals(2, routeDAO.findForAdmin(tag + "-北", 1, 10).size());

        Route route = routeDAO.findById(first.get(0).getId());
        assertNotNull(route);
        assertEquals(1, routeDAO.changeStatus(route.getId(), "closed"));
        assertEquals("closed", routeDAO.findById(route.getId()).getStatus());
    }

    @Test
    public void shipDirectorySupportsSearchPagingAndStatus() throws Exception {
        insertShip(tag + "-A");
        insertShip(tag + "-B");
        insertShip(tag + "-C");

        assertEquals(3, shipDAO.countForAdmin(tag));
        assertEquals(1, shipDAO.countForAdmin(tag + "-B"));
        assertEquals(2, shipDAO.findForAdmin(tag, 1, 2).size());
        assertEquals(1, shipDAO.findForAdmin(tag, 2, 2).size());

        Ship ship = shipDAO.findForAdmin(tag, 1, 1).get(0);
        assertEquals(1, shipDAO.changeStatus(ship.getId(), "disabled"));
        assertEquals("disabled", shipDAO.findById(ship.getId()).getStatus());
    }

    private void insertRoute(Connection conn, String name, String start, String end)
            throws SQLException {
        execute(conn, "INSERT INTO route"
                + "(route_name,start_port,end_port,duration_min,status,is_deleted) "
                + "VALUES (?,?,?,60,'active',0)", name, start, end);
    }

    private void insertShip(String name) throws SQLException {
        Ship ship = new Ship();
        ship.setShipName(name);
        ship.setTotalSeats(2);
        ship.setShipType("普通船");
        ship.setDescription("目录测试");
        assertTrue(shipDAO.insertWithSeats(ship) > 0);
    }

    private void execute(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }
}
