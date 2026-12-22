package dev.shipsandports.repository;

import dev.shipsandports.entity.ShipEntity;
import java.util.List;
import java.util.Map;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShipRepository extends CrudRepository<ShipEntity, Long> {
  /**
   * The ships in the port at the given moment: arrived at or before it, and left at or after it. A
   * ship without an end time (still in port, or an empty CSV cell) has not left: NULLIF turns an
   * empty end time into NULL, the same as in the summary query.
   */
  @Query(
      value =
          "SELECT  CAST (id AS INTEGER) as id , name, CAST (imo AS INTEGER) as imo, length, time_started FROM ship s "
              + "WHERE port_id = ?1 AND s.time_started <= ?2 "
              + "AND (NULLIF(TRIM(s.time_finished), '') IS NULL OR ?2 <= s.time_finished)",
      nativeQuery = true)
  List<Map<String, Object>> queryShipsInPortByDate(long port_id, String dateTime);

  /**
   * Summary of the stays that started in the window: distinct ships, average, shortest and longest
   * stay, and the IMO of the ship with the shortest and the longest stay (PostgreSQL only). Each
   * array_agg orders its own input, because an ORDER BY in the subquery is not kept once
   * COUNT(DISTINCT imo) makes PostgreSQL sort the rows by imo. justify_hours turns the average into
   * days and hours (25:20 becomes 1 day 01:20), the same form as the shortest and longest stay. A
   * ship without an end time (still in port, or an empty CSV cell) counts as a ship but not as a
   * stay: its duration is NULL, which AVG, MIN and MAX skip and the FILTER keeps out of the IMOs.
   */
  @Query(
      value =
          "SELECT "
              + "        CAST (COUNT(DISTINCT imo) AS INTEGER) AS unique, "
              + "        to_char(justify_hours(AVG(t1.duration)), 'YYYY-MM-DD HH24:MI:SS') AS avgTime, "
              + "        to_char(MIN(t1.duration), 'YYYY-MM-DD HH24:MI:SS') AS minTime, "
              + "        to_char(MAX(t1.duration), 'YYYY-MM-DD HH24:MI:SS') AS maxTime, "
              + "        CAST ((array_agg(imo ORDER BY t1.duration ASC, imo ASC) FILTER (WHERE t1.duration IS NOT NULL))[1] AS INTEGER) AS minTime_imo, "
              + "        CAST ((array_agg(imo ORDER BY t1.duration DESC, imo ASC) FILTER (WHERE t1.duration IS NOT NULL))[1] AS INTEGER) AS maxTime_imo "
              + "   FROM "
              + "        (SELECT s.imo, "
              + "            (TO_TIMESTAMP(NULLIF(TRIM(s.time_finished), ''), 'YYYY-MM-DD HH24:MI:SS') - TO_TIMESTAMP(s.time_started, 'YYYY-MM-DD HH24:MI:SS')) AS duration "
              + "        FROM ship s "
              + "        WHERE port_id = ?1 AND s.time_started BETWEEN ?2 AND ?3) AS t1 ",
      nativeQuery = true)
  Map<String, Object> queryShipsInPortSummary(long port_id, String startTime, String endTime);
}
