package com.receiptanalyzer.receipt.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.receiptanalyzer.receipt.entity.Receipt;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    List<Receipt> findAllByUser_EmailIgnoreCaseOrderByCreatedAtDesc(String email);

    @Query(
            value = """
                    select r from Receipt r
                    where lower(r.user.email) = lower(:email)
                      and (:storeName is null or lower(r.storeName) like lower(concat('%', :storeName, '%')))
                      and (:fromDate is null or r.purchaseDate >= :fromDate)
                      and (:toDate is null or r.purchaseDate <= :toDate)
                    """,
            countQuery = """
                    select count(r) from Receipt r
                    where lower(r.user.email) = lower(:email)
                      and (:storeName is null or lower(r.storeName) like lower(concat('%', :storeName, '%')))
                      and (:fromDate is null or r.purchaseDate >= :fromDate)
                      and (:toDate is null or r.purchaseDate <= :toDate)
                    """)
    Page<Receipt> findHistoryForUser(
            @Param("email") String email,
            @Param("storeName") String storeName,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable);

    @Query("""
            select r.currency as currency, sum(r.total) as total, count(r.id) as receiptCount
            from Receipt r
            where lower(r.user.email) = lower(:email)
              and (:fromDate is null or r.purchaseDate >= :fromDate)
              and (:toDate is null or r.purchaseDate <= :toDate)
            group by r.currency
            order by r.currency
            """)
    List<CurrencyExpenseAggregate> summarizeExpensesByCurrency(
            @Param("email") String email,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("""
            select year(r.purchaseDate) as purchaseYear, month(r.purchaseDate) as purchaseMonth,
                   r.currency as currency, sum(r.total) as total, count(r.id) as receiptCount
            from Receipt r
            where lower(r.user.email) = lower(:email)
              and r.purchaseDate is not null
              and (:fromDate is null or r.purchaseDate >= :fromDate)
              and (:toDate is null or r.purchaseDate <= :toDate)
            group by year(r.purchaseDate), month(r.purchaseDate), r.currency
            order by purchaseYear, purchaseMonth, currency
            """)
    List<MonthlyExpenseAggregate> summarizeExpensesByMonth(
            @Param("email") String email,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("""
            select r.storeName as storeName, r.currency as currency,
                   sum(r.total) as total, count(r.id) as receiptCount
            from Receipt r
            where lower(r.user.email) = lower(:email)
              and (:fromDate is null or r.purchaseDate >= :fromDate)
              and (:toDate is null or r.purchaseDate <= :toDate)
            group by r.storeName, r.currency
            order by r.storeName, r.currency
            """)
    List<StoreExpenseAggregate> summarizeExpensesByStore(
            @Param("email") String email,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("""
            select r.currency as currency, sum(r.subtotal) as subtotal,
                   sum(r.taxAmount) as taxAmount, sum(r.discounts) as discounts, sum(r.tip) as tip
            from Receipt r
            where lower(r.user.email) = lower(:email)
              and (:fromDate is null or r.purchaseDate >= :fromDate)
              and (:toDate is null or r.purchaseDate <= :toDate)
            group by r.currency
            order by r.currency
            """)
    List<ExpenseComponentsAggregate> summarizeExpenseComponentsByCurrency(
            @Param("email") String email,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("""
            select p.category as category, sum(p.quantity) as totalQuantity, count(p.id) as productCount
            from Product p join p.receipt r
            where lower(r.user.email) = lower(:email)
              and p.category is not null
              and (:fromDate is null or r.purchaseDate >= :fromDate)
              and (:toDate is null or r.purchaseDate <= :toDate)
            group by p.category
            order by totalQuantity desc, p.category asc
            """)
    List<ProductCategoryAggregate> summarizeProductsByCategory(
            @Param("email") String email,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable);

    @Query("""
            select p.name as name, sum(p.quantity) as totalQuantity,
                   count(distinct r.id) as receiptCount
            from Product p join p.receipt r
            where lower(r.user.email) = lower(:email)
              and (:fromDate is null or r.purchaseDate >= :fromDate)
              and (:toDate is null or r.purchaseDate <= :toDate)
            group by p.name
            order by totalQuantity desc, p.name asc
            """)
    List<TopProductAggregate> summarizeMostPurchasedProducts(
            @Param("email") String email,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable);

    Optional<Receipt> findByIdAndUser_EmailIgnoreCase(Long id, String email);

    boolean existsByIdAndUser_EmailIgnoreCase(Long id, String email);

    interface CurrencyExpenseAggregate {
        String getCurrency();

        BigDecimal getTotal();

        Long getReceiptCount();
    }

    interface MonthlyExpenseAggregate {
        Integer getPurchaseYear();

        Integer getPurchaseMonth();

        String getCurrency();

        BigDecimal getTotal();

        Long getReceiptCount();
    }

    interface StoreExpenseAggregate {
        String getStoreName();

        String getCurrency();

        BigDecimal getTotal();

        Long getReceiptCount();
    }

    interface ExpenseComponentsAggregate {
        String getCurrency();

        BigDecimal getSubtotal();

        BigDecimal getTaxAmount();

        BigDecimal getDiscounts();

        BigDecimal getTip();
    }

    interface ProductCategoryAggregate {
        String getCategory();

        BigDecimal getTotalQuantity();

        Long getProductCount();
    }

    interface TopProductAggregate {
        String getName();

        BigDecimal getTotalQuantity();

        Long getReceiptCount();
    }
}
