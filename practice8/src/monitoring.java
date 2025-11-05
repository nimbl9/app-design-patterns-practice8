import java.util.*;

interface IInternalDeliveryService {
    void DeliverOrder(String orderId);
    String GetDeliveryStatus(String orderId);
    double CalculateCost(double weight);
}

class InternalDeliveryService implements IInternalDeliveryService {
    private Map<String, String> statuses = new HashMap<>();
    public void DeliverOrder(String orderId) {
        System.out.println("внутренняя доставка начала обработку заказа " + orderId);
        statuses.put(orderId, "в пути");
    }
    public String GetDeliveryStatus(String orderId) {
        return statuses.getOrDefault(orderId, "нет данных");
    }
    public double CalculateCost(double weight) {
        return weight * 2.5;
    }
}

class ExternalLogisticsServiceA {
    public int ShipItem(int itemId) {
        System.out.println("служба А отправила товар " + itemId);
        return itemId + 1000;
    }
    public String TrackShipment(int shipmentId) {
        return "A: трек " + shipmentId + " доставляется";
    }
    public double GetShippingCost(int itemId) {
        return 10 + itemId * 0.3;
    }
}

class ExternalLogisticsServiceB {
    public String SendPackage(String packageInfo) {
        System.out.println("служба B отправила " + packageInfo);
        return "B" + new Random().nextInt(9000);
    }
    public String CheckPackageStatus(String trackingCode) {
        return "B: посылка " + trackingCode + " в пути";
    }
    public double EstimateFee(String packageInfo) {
        return 20.0;
    }
}

class ExternalLogisticsServiceC {
    public UUID createShipment(String destination, double weight) {
        System.out.println("служба C создала доставку в " + destination);
        return UUID.randomUUID();
    }
    public String getStatus(UUID id) {
        return "C: доставка " + id + " обрабатывается";
    }
    public double computeCharge(double weight, String priority) {
        return weight * ("fast".equals(priority) ? 7.5 : 4.0);
    }
}

class LogisticsAdapterA implements IInternalDeliveryService {
    private ExternalLogisticsServiceA serviceA = new ExternalLogisticsServiceA();
    private Map<String, Integer> map = new HashMap<>();
    public void DeliverOrder(String orderId) {
        try {
            int itemId = orderId.hashCode();
            int sid = serviceA.ShipItem(itemId);
            map.put(orderId, sid);
            System.out.println("адаптер A обработал заказ " + orderId);
        } catch (Exception e) {
            System.out.println("ошибка при доставке A: " + e.getMessage());
        }
    }
    public String GetDeliveryStatus(String orderId) {
        Integer sid = map.get(orderId);
        if (sid == null) return "A: нет данных";
        return serviceA.TrackShipment(sid);
    }
    public double CalculateCost(double weight) {
        return serviceA.GetShippingCost((int) weight);
    }
}

class LogisticsAdapterB implements IInternalDeliveryService {
    private ExternalLogisticsServiceB serviceB = new ExternalLogisticsServiceB();
    private Map<String, String> track = new HashMap<>();
    public void DeliverOrder(String orderId) {
        try {
            String code = serviceB.SendPackage("заказ " + orderId);
            track.put(orderId, code);
            System.out.println("адаптер B отправил заказ " + orderId);
        } catch (Exception e) {
            System.out.println("ошибка при доставке B: " + e.getMessage());
        }
    }
    public String GetDeliveryStatus(String orderId) {
        String code = track.get(orderId);
        if (code == null) return "B: нет данных";
        return serviceB.CheckPackageStatus(code);
    }
    public double CalculateCost(double weight) {
        return serviceB.EstimateFee("вес: " + weight);
    }
}

class LogisticsAdapterC implements IInternalDeliveryService {
    private ExternalLogisticsServiceC serviceC = new ExternalLogisticsServiceC();
    private Map<String, UUID> ids = new HashMap<>();
    public void DeliverOrder(String orderId) {
        try {
            UUID id = serviceC.createShipment("Алматы", new Random().nextDouble() + 1);
            ids.put(orderId, id);
            System.out.println("адаптер C отправил заказ " + orderId);
        } catch (Exception e) {
            System.out.println("ошибка при доставке C: " + e.getMessage());
        }
    }
    public String GetDeliveryStatus(String orderId) {
        UUID id = ids.get(orderId);
        if (id == null) return "C: нет данных";
        return serviceC.getStatus(id);
    }
    public double CalculateCost(double weight) {
        return serviceC.computeCharge(weight, weight > 3 ? "fast" : "normal");
    }
}

class DeliveryServiceFactory {
    public static IInternalDeliveryService getService(String type) {
        switch (type.toLowerCase()) {
            case "internal":
                return new InternalDeliveryService();
            case "a":
                return new LogisticsAdapterA();
            case "b":
                return new LogisticsAdapterB();
            case "c":
                return new LogisticsAdapterC();
            default:
                throw new IllegalArgumentException("неизвестный тип службы: " + type);
        }
    }
}

public class monitoring {
    public static void main(String[] args) {
        IInternalDeliveryService s1 = DeliveryServiceFactory.getService("internal");
        IInternalDeliveryService s2 = DeliveryServiceFactory.getService("a");
        IInternalDeliveryService s3 = DeliveryServiceFactory.getService("b");
        IInternalDeliveryService s4 = DeliveryServiceFactory.getService("c");

        System.out.println("========================");
        s1.DeliverOrder("ORD101");
        System.out.println(s1.GetDeliveryStatus("ORD101"));
        System.out.println("стоимость: " + s1.CalculateCost(4.5));
        System.out.println("========================");
        s2.DeliverOrder("ORD202");
        System.out.println(s2.GetDeliveryStatus("ORD202"));
        System.out.println("стоимость: " + s2.CalculateCost(7.0));
        System.out.println("========================");
        s3.DeliverOrder("ORD303");
        System.out.println(s3.GetDeliveryStatus("ORD303"));
        System.out.println("стоимость: " + s3.CalculateCost(2.3));
        System.out.println("========================");
        s4.DeliverOrder("ORD404");
        System.out.println(s4.GetDeliveryStatus("ORD404"));
        System.out.println("стоимость: " + s4.CalculateCost(4.8));
        System.out.println("========================");
    }
}