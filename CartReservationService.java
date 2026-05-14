import org.hibernate.Session;
import org.hibernate.Transaction;

import java.time.LocalDateTime;
import java.util.List;

public class CartReservationService {

    // Checkout và giữ hàng 15 phút
    public void checkout(Long customerId,
                         Long productId,
                         int quantity) {

        Session session = HibernateUtils
                .getSessionFactory()
                .openSession();

        Transaction tx = null;

        try {

            tx = session.beginTransaction();

            Product product = session.get(Product.class, productId);

            // Kiểm tra sản phẩm
            if (product == null) {
                throw new Exception("Sản phẩm không tồn tại");
            }

            // Kiểm tra tồn kho
            if (product.getStock() < quantity) {
                throw new Exception("Sản phẩm đã hết hàng");
            }

            // Trừ kho tạm thời
            product.setStock(product.getStock() - quantity);
            session.update(product);

            // Tạo đơn hàng PENDING
            Order order = new Order();

            order.setCustomerId(customerId);
            order.setProductId(productId);
            order.setQuantity(quantity);

            order.setStatus("PENDING");

            order.setCreatedAt(LocalDateTime.now());

            order.setExpiredAt(
                    LocalDateTime.now().plusMinutes(15)
            );

            session.save(order);

            tx.commit();

            System.out.println(
                    "Giữ hàng thành công trong 15 phút"
            );

        } catch (Exception e) {

            if (tx != null) {
                tx.rollback();
            }

            System.out.println(e.getMessage());

        } finally {

            session.close();
        }
    }

    // Thanh toán đơn hàng
    public void pay(Long orderId) {

        Session session = HibernateUtils
                .getSessionFactory()
                .openSession();

        Transaction tx = null;

        try {

            tx = session.beginTransaction();

            Order order = session.get(Order.class, orderId);

            if (order == null) {
                throw new Exception("Đơn hàng không tồn tại");
            }

            // Kiểm tra hết hạn
            if (order.getExpiredAt()
                    .isBefore(LocalDateTime.now())) {

                throw new Exception(
                        "Đơn hàng đã hết hạn"
                );
            }

            order.setStatus("PAID");

            session.update(order);

            tx.commit();

            System.out.println(
                    "Thanh toán thành công"
            );

        } catch (Exception e) {

            if (tx != null) {
                tx.rollback();
            }

            System.out.println(e.getMessage());

        } finally {

            session.close();
        }
    }

    // Scheduler hoàn kho
    public void releaseExpiredOrders() {

        Session session = HibernateUtils
                .getSessionFactory()
                .openSession();

        Transaction tx = null;

        try {

            tx = session.beginTransaction();

            List<Order> expiredOrders =
                    session.createQuery(
                            "FROM Order WHERE status = 'PENDING' " +
                            "AND expiredAt <= :now",
                            Order.class
                    )
                    .setParameter(
                            "now",
                            LocalDateTime.now()
                    )
                    .list();

            for (Order order : expiredOrders) {

                Product product = session.get(
                        Product.class,
                        order.getProductId()
                );

                // Nếu sản phẩm đã bị xóa
                if (product != null) {

                    // Hoàn kho
                    product.setStock(
                            product.getStock()
                            + order.getQuantity()
                    );

                    session.update(product);
                }

                // Đánh dấu hết hạn
                order.setStatus("EXPIRED");

                session.update(order);
            }

            tx.commit();

            System.out.println(
                    "Đã hoàn kho các đơn hết hạn"
            );

        } catch (Exception e) {

            if (tx != null) {
                tx.rollback();
            }

            System.out.println(
                    "Lỗi hoàn kho: " + e.getMessage()
            );

        } finally {

            session.close();
        }
    }
}