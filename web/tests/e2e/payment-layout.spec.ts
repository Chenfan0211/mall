import { expect, test } from '@playwright/test';

test('Sandbox 支付底栏在限宽桌面视口保留金额和按钮空间', async ({ page }) => {
    await page.setViewportSize({ width: 793, height: 900 });
    await page.goto('/#/pages/payment/index?orderId=1');

    const footer = page.locator('.pay-bottom');
    const amount = footer.locator(':scope > uni-view').first();
    const submit = footer.locator('.pay-submit');

    await expect(footer).toBeVisible();
    await expect(submit).toBeVisible();

    const [footerBox, amountBox, submitBox] = await Promise.all([
        footer.boundingBox(),
        amount.boundingBox(),
        submit.boundingBox()
    ]);

    expect(footerBox).not.toBeNull();
    expect(amountBox).not.toBeNull();
    expect(submitBox).not.toBeNull();
    expect(amountBox!.width, '应付金额区域不得被固定 rpx 按钮列挤压为 0').toBeGreaterThan(80);
    expect(submitBox!.width, '按钮不得超出底栏可用内容区').toBeLessThan(footerBox!.width - 80);
    expect(submitBox!.x + submitBox!.width, '按钮右边界不得溢出限宽底栏').toBeLessThanOrEqual(
        footerBox!.x + footerBox!.width
    );
    expect(submitBox!.height, '桌面 H5 限宽布局中按钮文案不得换行').toBeLessThan(90);
    expect(await submit.evaluate((element) => element.scrollWidth <= element.clientWidth),
        '按钮文案不得被 overflow 裁剪').toBe(true);
});
