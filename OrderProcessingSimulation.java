import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

class Order {
    private String orderId;
    private String customerId;
    private List<OrderItem> items;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private LocalDateTime createdAt;

    enum OrderStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    public Order(String orderId, String customerId) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.items = new ArrayList<>();
        this.totalAmount = BigDecimal.ZERO;
        this.status = OrderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public void addItem(OrderItem item) {
        items.add(item);
        totalAmount = totalAmount.add(item.getPrice());
    }

    public String getOrderId() {
        return orderId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}

class OrderItem {
    private String productName;
    private int quantity;
    private BigDecimal price;

    public OrderItem(String productName, int quantity, BigDecimal price) {
        this.productName = productName;
        this.quantity = quantity;
        this.price = price.multiply(BigDecimal.valueOf(quantity));
    }

    public BigDecimal getPrice() {
        return price;
    }
}

class OrderEvent {
    private String eventId;
    private String orderId;
    private String eventType;
    private LocalDateTime timestamp;
    private int retryCount;

    public OrderEvent(String orderId, String eventType) {
        this.eventId = UUID.randomUUID().toString();
        this.orderId = orderId;
        this.eventType = eventType;
        this.timestamp = LocalDateTime.now();
        this.retryCount = 0;
    }

    public String getEventId() {
        return eventId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getEventType() {
        return eventType;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void incrementRetry() {
        retryCount++;
    }
}

class MessageQueue {
    private Queue<OrderEvent> queue = new LinkedList<>();
    private Queue<OrderEvent> deadLetterQueue = new LinkedList<>();

    public void publish(OrderEvent event) {
        System.out.println("📤 Event Published: " + event.getEventType());
        queue.add(event);
    }

    public OrderEvent consume() {
        return queue.poll();
    }

    public void sendToDeadLetter(OrderEvent event) {
        System.out.println("❌Moved to Dead Letter Queue: " + event.getOrderId());
        deadLetterQueue.add(event);
    }
}

class OrderConsumer {
    private MessageQueue queue;

    public OrderConsumer(MessageQueue queue) {
        this.queue = queue;
    }

    public void processEvents() {
        OrderEvent event;

        while ((event = queue.consume()) != null) {
            try {
                System.out.println("⚙ Processing Order: " + event.getOrderId());

                if (new Random().nextInt(3) == 0) {
                    throw new Exception("Random Failure");
                }

                System.out.println("✅ Order Processed Successfully: " + event.getOrderId());

            } catch (Exception e) {
                event.incrementRetry();

                if (event.getRetryCount() <= 3) {
                    System.out.println("🔁 Retrying... Attempt: " + event.getRetryCount());
                    queue.publish(event);
                } else {
                    queue.sendToDeadLetter(event);
                }
            }
        }
    }
}

public class OrderProcessingSimulation {

    public static void main(String[] args) {

        System.out.println("=== Order Processing System (Simulation) ===");

        Order order = new Order("ORD123", "CUST101");

        order.addItem(new OrderItem("Laptop", 1, new BigDecimal("50000")));
        order.addItem(new OrderItem("Mouse", 2, new BigDecimal("500")));

        System.out.println("\n🧾 Order Created:");
        System.out.println("Order ID: " + order.getOrderId());
        System.out.println("Total Amount: ₹" + order.getTotalAmount());

        OrderEvent event = new OrderEvent(order.getOrderId(), "ORDER_CREATED");

        System.out.println("\n📌 Event Generated:");
        System.out.println("Event ID: " + event.getEventId());
        System.out.println("Event Type: " + event.getEventType());

        MessageQueue queue = new MessageQueue();
        queue.publish(event);

        OrderConsumer consumer = new OrderConsumer(queue);

        System.out.println("\n🚀 Processing Started...\n");
        consumer.processEvents();

        System.out.println("\n=== Flow Completed ===");
    }
}
