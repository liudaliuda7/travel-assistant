import { test, expect } from '@playwright/test';

test('AI行程导入白板-两天行程验证', async ({ page }) => {
  // 1. 登录
  await page.goto('http://localhost:5174/front/ai-plan');
  await page.fill('input[placeholder="请输入用户名"]', 'testuser');
  await page.fill('input[placeholder="请输入密码"]', '123456');
  await page.click('button:has-text("登录")');
  await page.waitForTimeout(2000);

  // 2. 生成2天北京行程
  await page.fill('input[placeholder="请输入目的地"]', '北京');
  await page.locator('.el-input-number__decrease').click(); // 减少天数
  await page.locator('.el-input-number__decrease').click(); // 再减少到2天
  await page.waitForTimeout(500);
  
  // 确认天数显示为2
  const daysInput = page.locator('.el-input-number__input');
  const daysValue = await daysInput.inputValue();
  console.log('规划天数:', daysValue);
  expect(daysValue).toBe('2');

  // 点击生成行程
  await page.click('button:has-text("生成行程")');
  await page.waitForTimeout(8000); // 等待AI生成

  // 3. 验证行程生成结果
  const scheduleTitle = page.locator('text=北京');
  await expect(scheduleTitle).toBeVisible({ timeout: 10000 });

  // 4. 点击导入白板
  await page.click('button:has-text("导入白板")');
  await page.waitForTimeout(1000);

  // 5. 选择房间并导入
  const roomItems = page.locator('.room-select-item');
  const roomCount = await roomItems.count();
  console.log('可选房间数:', roomCount);
  
  if (roomCount > 0) {
    await roomItems.first().click();
    await page.waitForTimeout(500);
    await page.click('button:has-text("确认导入")');
    await page.waitForTimeout(3000); // 等待导入完成

    // 6. 验证跳转到白板页面
    await page.waitForURL(/\/front\/room\/.*tab=whiteboard/, { timeout: 10000 });
    
    // 7. 验证白板天数显示为2天
    await page.waitForTimeout(2000);
    const dayHeaders = page.locator('.day-header, [class*="day"], text=第1天, text=第2天');
    const dayCount = await dayHeaders.count();
    console.log('白板显示天数:', dayCount);
    
    // 检查是否有第1天和第2天的标识
    const hasDay1 = await page.locator('text=第1天').isVisible().catch(() => false);
    const hasDay2 = await page.locator('text=第2天').isVisible().catch(() => false);
    const hasDay3 = await page.locator('text=第3天').isVisible().catch(() => false);
    
    console.log('第1天:', hasDay1);
    console.log('第2天:', hasDay2);
    console.log('第3天:', hasDay3);
    
    // 验证：应该有第1天和第2天，不应该有第3天
    expect(hasDay1).toBe(true);
    expect(hasDay2).toBe(true);
    expect(hasDay3).toBe(false);
    
    // 截图记录
    await page.screenshot({ path: 'whiteboard-2days.png', fullPage: true });
  } else {
    console.log('没有可用房间，跳过导入验证');
  }
});
