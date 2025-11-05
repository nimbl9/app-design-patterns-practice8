import java.time.LocalDate;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

interface IReport {
    String Generate();
    List<Map<String, Object>> getData();
}

class SalesReport implements IReport {
    private List<Map<String, Object>> data;
    SalesReport() {
        data = new ArrayList<>();
        data.add(row(LocalDate.of(2025, 1, 10), 120.5, "кроссовки", "Aibek"));
        data.add(row(LocalDate.of(2025, 2, 5), 45.0, "футболка", "Gulnar"));
        data.add(row(LocalDate.of(2025, 2, 20), 250.0, "смартфон", "Aibek"));
        data.add(row(LocalDate.of(2025, 3, 15), 15.75, "чехол", "Zhanar"));
        data.add(row(LocalDate.of(2025, 3, 20), 320.0, "планшет", "Nurzhan"));
    }
    private Map<String, Object> row(LocalDate d, double amt, String item, String user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "sale");
        m.put("date", d);
        m.put("amount", amt);
        m.put("item", item);
        m.put("user", user);
        return m;
    }
    public List<Map<String, Object>> getData() {
        return data.stream().collect(Collectors.toList());
    }
    public String Generate() {
        StringBuilder sb = new StringBuilder();
        sb.append("SalesReport\n");
        for (Map<String, Object> r : data) {
            sb.append(r.get("date")).append(" | ").append(r.get("user")).append(" | ").append(r.get("item")).append(" | ").append(r.get("amount")).append("\n");
        }
        return sb.toString();
    }
}

class UserReport implements IReport {
    private List<Map<String, Object>> data;
    UserReport() {
        data = new ArrayList<>();
        data.add(row("Aibek", "aibek@mail.kz", LocalDate.of(2024, 5, 1), "KZ", 5));
        data.add(row("Gulnar", "gulnar@mail.kz", LocalDate.of(2023, 11, 12), "KZ", 2));
        data.add(row("Zhanar", "zhanar@mail.ru", LocalDate.of(2024, 1, 9), "RU", 1));
        data.add(row("Nurzhan", "nurzhan@mail.kz", LocalDate.of(2022, 7, 3), "KZ", 12));
    }
    private Map<String, Object> row(String name, String email, LocalDate reg, String country, int orders) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "user");
        m.put("name", name);
        m.put("email", email);
        m.put("registered", reg);
        m.put("country", country);
        m.put("orders", orders);
        return m;
    }
    public List<Map<String, Object>> getData() {
        return data.stream().collect(Collectors.toList());
    }
    public String Generate() {
        StringBuilder sb = new StringBuilder();
        sb.append("UserReport\n");
        for (Map<String, Object> r : data) {
            sb.append(r.get("name")).append(" | ").append(r.get("email")).append(" | ").append(r.get("registered")).append(" | ").append(r.get("country")).append(" | ").append(r.get("orders")).append("\n");
        }
        return sb.toString();
    }
}

abstract class ReportDecorator implements IReport {
    protected IReport wrap;
    ReportDecorator(IReport r) { wrap = r; }
    public String Generate() { return wrap.Generate(); }
    public List<Map<String, Object>> getData() { return wrap.getData(); }
}

class DateFilterDecorator extends ReportDecorator {
    private LocalDate from;
    private LocalDate to;
    DateFilterDecorator(IReport r, LocalDate f, LocalDate t) {
        super(r);
        from = f;
        to = t;
    }
    public List<Map<String, Object>> getData() {
        return wrap.getData().stream()
                .filter(m -> {
                    Object d = m.get("date");
                    if (d instanceof LocalDate) {
                        LocalDate ld = (LocalDate) d;
                        return (from == null || !ld.isBefore(from)) && (to == null || !ld.isAfter(to));
                    }
                    Object rd = m.get("registered");
                    if (rd instanceof LocalDate) {
                        LocalDate ld = (LocalDate) rd;
                        return (from == null || !ld.isBefore(from)) && (to == null || !ld.isAfter(to));
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }
    public String Generate() {
        List<Map<String, Object>> d = getData();
        StringBuilder sb = new StringBuilder();
        sb.append("FilteredByDate\n");
        for (Map<String, Object> r : d) {
            sb.append(r.entrySet().stream().map(e -> e.getKey()+":"+e.getValue()).collect(Collectors.joining(" | "))).append("\n");
        }
        return sb.toString();
    }
}

class SortingDecorator extends ReportDecorator {
    private String criterion;
    private boolean asc;
    SortingDecorator(IReport r, String crit, boolean ascOrder) {
        super(r);
        criterion = crit;
        asc = ascOrder;
    }
    public List<Map<String, Object>> getData() {
        Comparator<Map<String, Object>> cmp = (a,b) -> 0;
        if ("date".equalsIgnoreCase(criterion)) {
            cmp = Comparator.comparing(m -> (LocalDate) (m.get("date") != null ? m.get("date") : m.get("registered")));
        } else if ("amount".equalsIgnoreCase(criterion)) {
            cmp = Comparator.comparingDouble(m -> ((Number) m.getOrDefault("amount", 0)).doubleValue());
        } else if ("orders".equalsIgnoreCase(criterion)) {
            cmp = Comparator.comparingInt(m -> ((Number) m.getOrDefault("orders", 0)).intValue());
        } else if ("name".equalsIgnoreCase(criterion)) {
            cmp = Comparator.comparing(m -> Objects.toString(m.getOrDefault("name","")));
        }
        if (!asc) cmp = cmp.reversed();
        return wrap.getData().stream().sorted(cmp).collect(Collectors.toList());
    }
    public String Generate() {
        List<Map<String, Object>> d = getData();
        StringBuilder sb = new StringBuilder();
        sb.append("SortedBy: ").append(criterion).append(asc ? " ASC" : " DESC").append("\n");
        for (Map<String, Object> r : d) {
            sb.append(r.entrySet().stream().map(e -> e.getKey()+":"+e.getValue()).collect(Collectors.joining(" | "))).append("\n");
        }
        return sb.toString();
    }
}

class CsvExportDecorator extends ReportDecorator {
    CsvExportDecorator(IReport r) { super(r); }
    public String Generate() {
        List<Map<String, Object>> d = getData();
        if (d.isEmpty()) return "";
        Set<String> cols = new LinkedHashSet<>();
        for (Map<String, Object> row : d) cols.addAll(row.keySet());
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", cols)).append("\n");
        for (Map<String, Object> row : d) {
            List<String> vals = new ArrayList<>();
            for (String c : cols) {
                Object v = row.get(c);
                vals.add(v == null ? "" : v.toString());
            }
            sb.append(String.join(",", vals)).append("\n");
        }
        return sb.toString();
    }
    public List<Map<String, Object>> getData() { return wrap.getData(); }
}

class PdfExportDecorator extends ReportDecorator {
    PdfExportDecorator(IReport r) { super(r); }
    public String Generate() {
        String body = wrap.Generate();
        StringBuilder sb = new StringBuilder();
        sb.append("<<PDF_FILE_BEGIN>>\n");
        sb.append("Report Title: Generated PDF\n\n");
        sb.append(body).append("\n");
        sb.append("<<PDF_FILE_END>>");
        return sb.toString();
    }
}

class AmountFilterDecorator extends ReportDecorator {
    private double min;
    private double max;
    AmountFilterDecorator(IReport r, double minA, double maxA) { super(r); min = minA; max = maxA; }
    public List<Map<String, Object>> getData() {
        return wrap.getData().stream()
                .filter(m -> {
                    Object o = m.get("amount");
                    if (o instanceof Number) {
                        double v = ((Number) o).doubleValue();
                        return v >= min && v <= max;
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }
    public String Generate() {
        List<Map<String, Object>> d = getData();
        StringBuilder sb = new StringBuilder();
        sb.append("FilteredByAmount\n");
        for (Map<String, Object> r : d) {
            sb.append(r.getOrDefault("date", r.getOrDefault("registered",""))).append(" | ").append(r.getOrDefault("user", r.getOrDefault("name",""))).append(" | ").append(r.getOrDefault("amount", r.getOrDefault("orders",""))).append("\n");
        }
        return sb.toString();
    }
}

class UserAttributeFilterDecorator extends ReportDecorator {
    private Predicate<Map<String,Object>> pred;
    UserAttributeFilterDecorator(IReport r, Predicate<Map<String,Object>> p) { super(r); pred = p; }
    public List<Map<String, Object>> getData() {
        return wrap.getData().stream().filter(pred).collect(Collectors.toList());
    }
    public String Generate() {
        List<Map<String, Object>> d = getData();
        StringBuilder sb = new StringBuilder();
        sb.append("FilteredUsers\n");
        for (Map<String, Object> r : d) {
            sb.append(r.get("name")).append(" | ").append(r.get("email")).append(" | ").append(r.get("country")).append(" | orders:").append(r.get("orders")).append("\n");
        }
        return sb.toString();
    }
}

class ReportBuilder {
    private IReport base;
    private List<ReportDecorator> decs = new ArrayList<>();
    ReportBuilder(IReport base) { this.base = base; }
    ReportBuilder addDateFilter(LocalDate f, LocalDate t) { base = new DateFilterDecorator(base, f, t); return this; }
    ReportBuilder addSorting(String crit, boolean asc) { base = new SortingDecorator(base, crit, asc); return this; }
    ReportBuilder addCsvExport() { base = new CsvExportDecorator(base); return this; }
    ReportBuilder addPdfExport() { base = new PdfExportDecorator(base); return this; }
    ReportBuilder addAmountFilter(double min, double max) { base = new AmountFilterDecorator(base, min, max); return this; }
    ReportBuilder addUserAttrFilter(Predicate<Map<String,Object>> p) { base = new UserAttributeFilterDecorator(base, p); return this; }
    IReport build() { return base; }
}

public class decorator {
    public static void main(String[] args) {
        IReport sales = new SalesReport();
        IReport users = new UserReport();

        IReport r1 = new ReportBuilder(sales)
                .addDateFilter(LocalDate.of(2025,2,1), LocalDate.of(2025,3,31))
                .addSorting("amount", false)
                .addCsvExport()
                .build();

        System.out.println("========================");
        System.out.println(r1.Generate());
        System.out.println("========================");

        IReport r2 = new ReportBuilder(users)
                .addUserAttrFilter(m -> "KZ".equals(m.get("country")) && ((Integer)m.get("orders")) >= 3)
                .addSorting("name", true)
                .addPdfExport()
                .build();

        System.out.println(r2.Generate());
        System.out.println("========================");

        IReport r3 = new ReportBuilder(sales)
                .addAmountFilter(50, 300)
                .addSorting("date", true)
                .build();

        System.out.println(r3.Generate());
        System.out.println("========================");

        IReport r4 = new ReportBuilder(sales)
                .addCsvExport()
                .build();

        System.out.println(r4.Generate());
        System.out.println("========================");

        IReport r5 = new ReportBuilder(users)
                .addDateFilter(LocalDate.of(2024,1,1), LocalDate.of(2025,12,31))
                .addCsvExport()
                .build();

        System.out.println(r5.Generate());
        System.out.println("========================");
    }
}