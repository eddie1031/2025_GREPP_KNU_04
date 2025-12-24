package io.eddie.demo.common.config;

import io.eddie.demo.domain.accounts.model.dto.CreateAccountRequest;
import io.eddie.demo.domain.accounts.model.entity.Account;
import io.eddie.demo.domain.accounts.service.AccountService;
import io.eddie.demo.domain.carts.model.entity.Cart;
import io.eddie.demo.domain.carts.model.entity.CartItem;
import io.eddie.demo.domain.carts.model.vo.CreateCartItemRequest;
import io.eddie.demo.domain.carts.service.CartService;
import io.eddie.demo.domain.deposits.model.entity.Deposit;
import io.eddie.demo.domain.deposits.model.entity.DepositHistory;
import io.eddie.demo.domain.deposits.service.DepositService;
import io.eddie.demo.domain.orders.model.entity.Orders;
import io.eddie.demo.domain.orders.model.vo.CreateOrderRequest;
import io.eddie.demo.domain.orders.service.OrderService;
import io.eddie.demo.domain.products.model.dto.UpsertProductRequest;
import io.eddie.demo.domain.products.model.entity.Product;
import io.eddie.demo.domain.products.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

@Slf4j
@Component
@Profile("!prod")
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final AccountService accountService;
    private final ProductService productService;
    private final CartService cartService;

    private final DepositService depositService;

    private final OrderService orderService;

    @Override
    public void run(ApplicationArguments args) throws Exception {

        List<Cart> cartList = new ArrayList<>();

        List<Account> accountList = IntStream.rangeClosed(1, 5)
                .mapToObj(i -> accountService.create(new CreateAccountRequest("user%d".formatted(i), "user%d".formatted(i), "user%d@user.com".formatted(i))))
                .toList();

        List<Product> productList = IntStream.rangeClosed(1, 100)
                .mapToObj(i -> productService.save(
                        accountList.get(i % accountList.size()).getCode()
                        , new UpsertProductRequest("product%d".formatted(i), "product%d description".formatted(i), randomPrice())
                ))
                .toList();

        Account targetAccount = accountList.getFirst();
        Product targetProduct = productList.get(10);

        Product tempProduct = productService.save(targetAccount.getCode(), new UpsertProductRequest("주문제작 상품", "이것은 테스트를 위한 상품입니다.", 10L));

        CreateCartItemRequest createCartItemRequest = new CreateCartItemRequest(
                tempProduct.getCode(),
                tempProduct.getName(),
                tempProduct.getPrice(),
                3
        );

        CartItem targetItem = cartService.appendItem(targetAccount.getCode(), createCartItemRequest);

        // 오류 시나리오
//        Account otherAccount = accountList.getLast();
//        CartItem error = cartService.getItem(otherAccount.getCode(), cartList.getFirst().getCode());

        CartItem increased = cartService.increaseQuantity(targetAccount.getCode(), targetItem.getCode());
        log.info("%%increased.getQuantity() = {}", increased.getQuantity());

        CartItem decreased = cartService.decreaseQuantity(targetAccount.getCode(), targetItem.getCode());
        log.info("%%decreased.getQuantity() = {}", decreased.getQuantity());

        // 장바구니 아이템 삭제
//        cartService.deleteItem(targetAccount.getCode(), targetItem.getCode());

        depositService.charge(
                targetAccount.getCode(),
                DepositHistory.DepositHistoryType.CHARGE_TRANSFER,
                100_000_000L
        );

        Deposit targetDeposit1 = depositService.getByAccountCode(targetAccount.getCode());
        log.info("targetDeposit1.getBalance() = {}", targetDeposit1.getBalance());

        depositService.withdraw(
                targetAccount.getCode(),
                DepositHistory.DepositHistoryType.PAYMENT_TOSS,
                30_000L
        );

        Deposit targetDeposit2 = depositService.getByAccountCode(targetAccount.getCode());
        log.info("targetDeposit2.getBalance() = {}", targetDeposit2.getBalance());

//        Orders order = orderService.createOrder(
//                targetAccount.getCode(),
//                new CreateOrderRequest(
//                        List.of(decreased.getCode())
//                )
//        );

        log.info("%%account code = {}", targetAccount.getCode());

    }

    private Long randomPrice() {
        return Math.abs(new Random().nextLong() % 1000000);
    }

}
