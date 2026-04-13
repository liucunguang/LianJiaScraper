#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
链家爬虫 Playwright 测试脚本（Python 版）
用于快速验证 Playwright 是否可以成功爬取链家数据
"""

from playwright.sync_api import sync_playwright
import time
import random

def scrape_lianjia_test(page_num="pg1"):
    """测试爬取链家"""
    print("=" * 60)
    print("链家爬虫 Playwright 测试")
    print("=" * 60)
    
    base_url = "https://sh.lianjia.com/ershoufang/"
    full_url = base_url + page_num
    
    user_agents = [
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
    ]
    
    with sync_playwright() as p:
        # 启动浏览器
        print("\n[1/5] 启动浏览器...")
        browser = p.chromium.launch(
            headless=True,
            args=[
                "--no-sandbox",
                "--disable-setuid-sandbox",
                "--disable-dev-shm-usage",
            ]
        )
        
        # 创建上下文
        print("[2/5] 创建浏览器上下文...")
        context = browser.new_context(
            user_agent=random.choice(user_agents),
            viewport={"width": 1920, "height": 1080},
            locale="zh-CN"
        )
        
        # 创建页面
        print("[3/5] 访问页面：" + full_url)
        page = context.new_page()
        response = page.goto(full_url, wait_until="domcontentloaded", timeout=30000)
        
        # 检查状态码
        if response.status != 200:
            print(f"[ERROR] 页面返回状态码：{response.status}")
            browser.close()
            return []
        
        # 等待页面加载
        print("[4/5] 等待页面加载...")
        page.wait_for_timeout(5000)
        
        # 检查标题
        title = page.title()
        print(f"页面标题：{title}")
        
        if "验证码" in title or "CAPTCHA" in title:
            print("[ERROR] 触发验证码页面")
            browser.close()
            return []
        
        # 等待房源列表
        try:
            page.wait_for_selector("ul.sellListContent", timeout=10000)
            print("[OK] 找到房源列表")
        except Exception as e:
            print(f"[ERROR] 未找到房源列表：{e}")
            browser.close()
            return []
        
        # 提取数据
        print("[5/5] 提取房源数据...")
        listings = page.query_selector_all("ul.sellListContent li.clearfix")
        print(f"找到 {len(listings)} 套房源\n")
        
        houses = []
        for i, listing in enumerate(listings[:5]):  # 只显示前 5 套
            try:
                title_el = listing.query_selector("div.title a")
                price_el = listing.query_selector("div.totalPrice span")
                house_info_el = listing.query_selector("div.houseInfo")
                
                if title_el and price_el:
                    house = {
                        "title": title_el.inner_text().strip(),
                        "price": price_el.inner_text().strip(),
                        "house_info": house_info_el.inner_text().strip() if house_info_el else "",
                    }
                    houses.append(house)
                    
                    print(f"{i+1}. {house['title']}")
                    print(f"   价格：{house['price']}")
                    print(f"   信息：{house['house_info']}\n")
            except Exception as e:
                print(f"[WARN] 提取失败：{e}")
        
        browser.close()
        return houses

if __name__ == "__main__":
    houses = scrape_lianjia_test("pg1")
    
    print("=" * 60)
    print(f"测试完成，共找到 {len(houses)} 套房源")
    print("=" * 60)
