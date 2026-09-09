import { expect, test } from '@playwright/test';

test('没有可售后商品时禁止上传凭证和提交申请', async ({ page }) => {
    await page.route('http://127.0.0.1:5175/api/**', async (route) => {
        await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify({ code: 0, msg: 'ok', data: { list: [], total: 0 } })
        });
    });

    await page.goto('/#/pages/aftersale/apply?orderId=1');

    await expect(page.getByText('暂无可申请售后的订单')).toBeVisible();
    await expect(page.locator('uni-button.upload-btn')).toHaveAttribute('disabled', 'true');
    await expect(page.locator('uni-button.primary')).toHaveAttribute('disabled', 'true');
});
