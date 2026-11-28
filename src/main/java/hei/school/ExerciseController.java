package hei.school;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExerciseController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/exercises")
    public List<Exercise> list() {
        return jdbcTemplate.query("SELECT * FROM exercise ORDER BY deadline", (rs, i) -> {
            Exercise e = new Exercise();
            e.setId(rs.getLong("id"));
            e.setTeacherId(rs.getLong("teacher_id"));
            e.setTitle(rs.getString("title"));
            e.setDescription(rs.getString("description"));
            e.setMaxPoints(rs.getDouble("max_points"));
            e.setDeadline(rs.getObject("deadline", LocalDate.class));
            e.setDurationMinutes(rs.getObject("duration_minutes", Integer.class));
            return e;
        });
    }

    @GetMapping("/exercises/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        List<Exercise> found = jdbcTemplate.query("SELECT * FROM exercise WHERE id = ?", (rs, i) -> {
            Exercise e = new Exercise();
            e.setId(rs.getLong("id"));
            e.setTeacherId(rs.getLong("teacher_id"));
            e.setTitle(rs.getString("title"));
            e.setDescription(rs.getString("description"));
            e.setMaxPoints(rs.getDouble("max_points"));
            e.setDeadline(rs.getObject("deadline", LocalDate.class));
            e.setDurationMinutes(rs.getObject("duration_minutes", Integer.class));
            return e;
        }, id);
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        return ResponseEntity.ok(found.get(0));
    }

    @PostMapping("/exercises/{id}/start")
    public ResponseEntity<?> start(@PathVariable long id, @RequestBody Map<String, Object> body) {
        Object studentIdValue = body.get("studentId");
        if (!(studentIdValue instanceof Integer || studentIdValue instanceof Long)
                || ((Number) studentIdValue).longValue() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "studentId doit être un entier positif"));
        }
        long studentId = ((Number) studentIdValue).longValue();

        List<Integer> durations = jdbcTemplate.query("SELECT duration_minutes FROM exercise WHERE id = ?",
                (rs, i) -> rs.getObject("duration_minutes", Integer.class), id);
        if (durations.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        boolean studentExists = Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM student WHERE id = ?)", Boolean.class, studentId));
        if (!studentExists) {
            return ResponseEntity.status(404).body(Map.of("error", "Étudiant introuvable"));
        }
        Integer durationMinutes = durations.getFirst();
        if (durationMinutes == null) {
            return ResponseEntity.status(422).body(Map.of("error", "Cet exercice n'est pas minuté"));
        }

        jdbcTemplate.update("""
                INSERT INTO exercise_start (exercise_id, student_id, started_at) VALUES (?, ?, ?)
                ON CONFLICT (exercise_id, student_id) DO NOTHING
                """, id, studentId, LocalDateTime.now());
        LocalDateTime startedAt = jdbcTemplate.queryForObject(
                "SELECT started_at FROM exercise_start WHERE exercise_id = ? AND student_id = ?",
                (rs, i) -> rs.getObject("started_at", LocalDateTime.class), id, studentId);

        return ResponseEntity.ok(Map.of("startedAt", startedAt, "endsAt", startedAt.plusMinutes(durationMinutes)));
    }

    @PostMapping("/exercises")
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        if (title == null || title.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Le titre est obligatoire"));
        }
        LocalDate deadline = null;
        if (body.get("deadline") != null) {
            try {
                deadline = LocalDate.parse((String) body.get("deadline"));
            } catch (DateTimeParseException | ClassCastException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", "L'échéance doit être au format AAAA-MM-JJ"));
            }
            if (deadline.isBefore(LocalDate.now())) {
                return ResponseEntity.badRequest().body(Map.of("error", "L'échéance doit être dans le futur"));
            }
        }
        Integer durationMinutes = null;
        Object duration = body.get("durationMinutes");
        if (duration != null) {
            String durationError = "La durée doit être un entier positif en minutes";
            if (!(duration instanceof Number number)) {
                return ResponseEntity.badRequest().body(Map.of("error", durationError));
            }
            try {
                durationMinutes = new BigDecimal(number.toString()).intValueExact();
            } catch (ArithmeticException | NumberFormatException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", durationError));
            }
            if (durationMinutes <= 0) {
                return ResponseEntity.badRequest().body(Map.of("error", durationError));
            }
        }
        if (deadline == null && durationMinutes == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Indiquez une échéance ou une durée en minutes"));
        }
        double maxPoints = 20;
        if (body.get("maxPoints") != null) {
            maxPoints = ((Number) body.get("maxPoints")).doubleValue();
        }
        if (maxPoints <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Le barème doit être positif"));
        }
        // TODO: get the logged-in teacher once authentication exists
        long teacherId = 1;
        if (body.get("teacherId") != null) {
            teacherId = ((Number) body.get("teacherId")).longValue();
        }

        jdbcTemplate.update(
                "INSERT INTO exercise (teacher_id, title, description, max_points, deadline, duration_minutes) VALUES (?, ?, ?, ?, ?, ?)",
                teacherId, title, body.get("description"), maxPoints, deadline, durationMinutes);
        Long id = jdbcTemplate.queryForObject("SELECT max(id) FROM exercise", Long.class);

        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("title", title);
        result.put("maxPoints", maxPoints);
        result.put("deadline", deadline);
        if (durationMinutes != null) {
            result.put("durationMinutes", durationMinutes);
        }
        System.out.println("Nouvel exercice créé : " + title + " (id " + id + ")");
        return ResponseEntity.status(201).body(result);
    }
}
