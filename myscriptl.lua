-- ZyroBox | Full Stage 1 + Stage 2 (5s Fake + Real Load, Compact Toasts, Yellow Float, Red Kill)
local Players = game:GetService("Players")
local RunService = game:GetService("RunService")
local Stats = game:GetService("Stats")
local TweenService = game:GetService("TweenService")
local UserInputService = game:GetService("UserInputService")
local Lighting = game:GetService("Lighting")

local player = Players.LocalPlayer
local playerGui = player:WaitForChild("PlayerGui")

local ICON_ID = "rbxassetid://129530691027505"
local BRAND_NAME = "ZyroBox"
local TAGLINE = "Precision Modular Suite"
local FAKE_LOAD_SECONDS = 5
local MAX_TOASTS = 3
local DEFAULT_DURATION = 4.5

local GAME_PROFILES = {
	[142823291] = { name = "Murder Mystery 2", mode = "MM2_DEDICATED" },
}

local function getGameProfile()
	local p = GAME_PROFILES[game.PlaceId]
	return p and p.name or "Universal Hub", p and p.mode or "ALL_GAMES"
end

local function getRuntimeInfo()
	local name, ver = "Roblox Studio", "Luau VM"
	if identifyexecutor then
		local ok, n, v = pcall(identifyexecutor)
		if ok and n then
			name = tostring(n)
			ver = v and tostring(v) or "Runtime"
		end
	end
	return name, ver
end

for _, name in ipairs({ "ZyroBox_BootUI", "ZyroBox_HubUI" }) do
	local old = playerGui:FindFirstChild(name)
	if old then old:Destroy() end
end

local connections = {}
local isKilled = false

local function trackConn(conn)
	table.insert(connections, conn)
	return conn
end

local function tween(inst, dur, props, style, dir)
	local t = TweenService:Create(
		inst,
		TweenInfo.new(dur, style or Enum.EasingStyle.Quint, dir or Enum.EasingDirection.Out),
		props
	)
	t:Play()
	return t
end

local function corner(parent, r)
	local c = Instance.new("UICorner")
	c.CornerRadius = UDim.new(0, r)
	c.Parent = parent
end

local function stroke(parent, color, trans, thick)
	local s = Instance.new("UIStroke")
	s.Color = color or Color3.fromRGB(255, 255, 255)
	s.Transparency = trans or 0.85
	s.Thickness = thick or 1
	s.ApplyStrokeMode = Enum.ApplyStrokeMode.Border
	s.Parent = parent
end

local screenGui = Instance.new("ScreenGui")
screenGui.Name = "ZyroBox_HubUI"
screenGui.IgnoreGuiInset = true
screenGui.ResetOnSpawn = false
screenGui.ZIndexBehavior = Enum.ZIndexBehavior.Sibling
screenGui.DisplayOrder = 2147483647
screenGui.Parent = playerGui

local blur = Instance.new("BlurEffect")
blur.Name = "ZyroBox_BootBlur"
blur.Size = 0
blur.Parent = Lighting

-- Compact Toast Stack (Bottom-Right, max 3)
local toastHolder = Instance.new("Frame")
toastHolder.AnchorPoint = Vector2.new(1, 1)
toastHolder.Position = UDim2.new(1, -14, 1, -14)
toastHolder.Size = UDim2.fromOffset(280, 196)
toastHolder.BackgroundTransparency = 1
toastHolder.ZIndex = 80
toastHolder.Parent = screenGui

local activeToasts = {}

local function layoutToasts()
	local y = 0
	for i = #activeToasts, 1, -1 do
		local e = activeToasts[i]
		local h = 54
		pcall(function()
			tween(e.frame, 0.2, { Position = UDim2.new(1, 0, 1, -y - h) })
		end)
		y += h + 6
	end
end

local function removeToast(entry, instant)
	local idx = table.find(activeToasts, entry)
	if idx then table.remove(activeToasts, idx) end
	entry.alive = false
	if entry.keyConn then
		pcall(function() entry.keyConn:Disconnect() end)
	end

	if instant then
		if entry.frame then entry.frame:Destroy() end
		layoutToasts()
		return
	end

	local ok, out = pcall(function()
		return tween(entry.frame, 0.2, { Position = UDim2.new(1, 310, 1, entry.frame.Position.Y.Offset) })
	end)
	layoutToasts()
	if ok and out then
		out.Completed:Once(function()
			if entry.frame then entry.frame:Destroy() end
		end)
	elseif entry.frame then
		entry.frame:Destroy()
	end
end

local function pushToast(titleText, bodyText, duration)
	if isKilled then return end
	duration = duration or DEFAULT_DURATION
	while #activeToasts >= MAX_TOASTS do
		removeToast(activeToasts[1], true)
	end

	local frame = Instance.new("Frame")
	frame.AnchorPoint = Vector2.new(1, 1)
	frame.Position = UDim2.new(1, 310, 1, 0)
	frame.Size = UDim2.fromOffset(274, 54)
	frame.BackgroundColor3 = Color3.fromRGB(18, 22, 31)
	frame.BackgroundTransparency = 0.08
	frame.BorderSizePixel = 0
	frame.Parent = toastHolder
	corner(frame, 10)
	stroke(frame, Color3.fromRGB(115, 195, 255), 0.78, 1)

	local iconBtn = Instance.new("ImageButton")
	iconBtn.AnchorPoint = Vector2.new(0, 0.5)
	iconBtn.Position = UDim2.new(0, 8, 0.5, 0)
	iconBtn.Size = UDim2.fromOffset(28, 28)
	iconBtn.BackgroundTransparency = 1
	iconBtn.Image = ICON_ID
	iconBtn.ScaleType = Enum.ScaleType.Fit
	iconBtn.Parent = frame

	local closeBtn = Instance.new("TextButton")
	closeBtn.AnchorPoint = Vector2.new(1, 0.5)
	closeBtn.Position = UDim2.new(1, -8, 0.5, 0)
	closeBtn.Size = UDim2.fromOffset(20, 20)
	closeBtn.BackgroundColor3 = Color3.fromRGB(255, 85, 95)
	closeBtn.BackgroundTransparency = 0.25
	closeBtn.Font = Enum.Font.GothamBold
	closeBtn.Text = "X"
	closeBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
	closeBtn.TextSize = 10
	closeBtn.Parent = frame
	corner(closeBtn, 999)

	local tTitle = Instance.new("TextLabel")
	tTitle.Position = UDim2.new(0, 42, 0, 6)
	tTitle.Size = UDim2.new(1, -70, 0, 15)
	tTitle.BackgroundTransparency = 1
	tTitle.Font = Enum.Font.GothamBold
	tTitle.Text = titleText
	tTitle.TextColor3 = Color3.fromRGB(245, 248, 255)
	tTitle.TextSize = 11
	tTitle.TextXAlignment = Enum.TextXAlignment.Left
	tTitle.Parent = frame

	local tBody = Instance.new("TextLabel")
	tBody.Position = UDim2.new(0, 42, 0, 21)
	tBody.Size = UDim2.new(1, -70, 0, 24)
	tBody.BackgroundTransparency = 1
	tBody.Font = Enum.Font.Gotham
	tBody.Text = bodyText
	tBody.TextColor3 = Color3.fromRGB(165, 178, 198)
	tBody.TextSize = 10
	tBody.TextWrapped = true
	tBody.TextXAlignment = Enum.TextXAlignment.Left
	tBody.TextYAlignment = Enum.TextYAlignment.Top
	tBody.Parent = frame

	local bar = Instance.new("Frame")
	bar.Position = UDim2.new(0, 8, 1, -3)
	bar.Size = UDim2.new(1, -16, 0, 2)
	bar.BackgroundColor3 = Color3.fromRGB(115, 195, 255)
	bar.BorderSizePixel = 0
	bar.Parent = frame
	corner(bar, 999)

	local entry = { frame = frame, alive = true, keyConn = nil }
	table.insert(activeToasts, entry)
	layoutToasts()

	iconBtn.MouseButton1Click:Connect(function() removeToast(entry, false) end)
	closeBtn.MouseButton1Click:Connect(function() removeToast(entry, false) end)
	entry.keyConn = UserInputService.InputBegan:Connect(function(input, gp)
		if not gp and input.KeyCode == Enum.KeyCode.C then
			removeToast(entry, false)
		end
	end)

	pcall(function()
		tween(bar, duration, { Size = UDim2.new(0, 0, 0, 2) }, Enum.EasingStyle.Linear)
	end)
	task.delay(duration, function()
		if entry.alive then removeToast(entry, false) end
	end)
end

-- Boot Overlay
local backdrop = Instance.new("Frame")
backdrop.Position = UDim2.fromOffset(-4, -4)
backdrop.Size = UDim2.new(1, 8, 1, 8)
backdrop.BackgroundColor3 = Color3.fromRGB(10, 12, 18)
backdrop.BackgroundTransparency = 0.35
backdrop.BorderSizePixel = 0
backdrop.ZIndex = 40
backdrop.Parent = screenGui

local center = Instance.new("Frame")
center.AnchorPoint = Vector2.new(0.5, 0.5)
center.Position = UDim2.fromScale(0.5, 0.5)
center.Size = UDim2.fromOffset(300, 210)
center.BackgroundTransparency = 1
center.Parent = backdrop

local cLayout = Instance.new("UIListLayout", center)
cLayout.HorizontalAlignment = Enum.HorizontalAlignment.Center
cLayout.VerticalAlignment = Enum.VerticalAlignment.Center
cLayout.SortOrder = Enum.SortOrder.LayoutOrder
cLayout.Padding = UDim.new(0, 8)

local bootIcon = Instance.new("ImageLabel")
bootIcon.Size = UDim2.fromOffset(74, 74)
bootIcon.BackgroundTransparency = 1
bootIcon.Image = ICON_ID
bootIcon.ScaleType = Enum.ScaleType.Fit
bootIcon.LayoutOrder = 1
bootIcon.Parent = center

local bootTitle = Instance.new("TextLabel")
bootTitle.Size = UDim2.new(1, 0, 0, 30)
bootTitle.BackgroundTransparency = 1
bootTitle.Font = Enum.Font.GothamBold
bootTitle.Text = BRAND_NAME
bootTitle.TextColor3 = Color3.fromRGB(246, 249, 255)
bootTitle.TextSize = 26
bootTitle.LayoutOrder = 2
bootTitle.Parent = center

local bootTag = Instance.new("TextLabel")
bootTag.Size = UDim2.new(1, 0, 0, 16)
bootTag.BackgroundTransparency = 1
bootTag.Font = Enum.Font.Gotham
bootTag.Text = TAGLINE
bootTag.TextColor3 = Color3.fromRGB(165, 178, 198)
bootTag.TextSize = 12
bootTag.LayoutOrder = 3
bootTag.Parent = center

local track = Instance.new("Frame")
track.Size = UDim2.fromOffset(210, 4)
track.BackgroundColor3 = Color3.fromRGB(255, 255, 255)
track.BackgroundTransparency = 0.85
track.BorderSizePixel = 0
track.LayoutOrder = 4
track.Parent = center
corner(track, 999)

local fill = Instance.new("Frame")
fill.Size = UDim2.fromScale(0, 1)
fill.BackgroundColor3 = Color3.fromRGB(115, 195, 255)
fill.BorderSizePixel = 0
fill.Parent = track
corner(fill, 999)

local statusLbl = Instance.new("TextLabel")
statusLbl.Size = UDim2.new(1, 0, 0, 16)
statusLbl.BackgroundTransparency = 1
statusLbl.Font = Enum.Font.GothamMedium
statusLbl.Text = "Initializing..."
statusLbl.TextColor3 = Color3.fromRGB(145, 160, 180)
statusLbl.TextSize = 11
statusLbl.LayoutOrder = 5
statusLbl.Parent = center

-- Floating Yellow Icon
local floatBtn = Instance.new("ImageButton")
floatBtn.Name = "ZyroBox_FloatIcon"
floatBtn.AnchorPoint = Vector2.new(0, 0.5)
floatBtn.Position = UDim2.new(0, 16, 0.5, 0)
floatBtn.Size = UDim2.fromOffset(52, 52)
floatBtn.BackgroundColor3 = Color3.fromRGB(22, 26, 36)
floatBtn.BackgroundTransparency = 0.05
floatBtn.Image = ICON_ID
floatBtn.ScaleType = Enum.ScaleType.Fit
floatBtn.Visible = false
floatBtn.ZIndex = 60
floatBtn.Parent = screenGui
corner(floatBtn, 999)
stroke(floatBtn, Color3.fromRGB(250, 204, 21), 0.15, 2)

-- Main Hub
local hub = Instance.new("Frame")
hub.Name = "MainHub"
hub.AnchorPoint = Vector2.new(0.5, 0.5)
hub.Position = UDim2.fromScale(0.5, 0.54)
hub.Size = UDim2.new(0.86, 0, 0.72, 0)
hub.BackgroundColor3 = Color3.fromRGB(16, 20, 29)
hub.BackgroundTransparency = 0.06
hub.Visible = false
hub.BorderSizePixel = 0
hub.ZIndex = 10
hub.Parent = screenGui
corner(hub, 16)
stroke(hub, Color3.fromRGB(115, 195, 255), 0.78, 1.2)

local sizeConstraint = Instance.new("UISizeConstraint", hub)
sizeConstraint.MinSize = Vector2.fromOffset(330, 260)
sizeConstraint.MaxSize = Vector2.fromOffset(640, 410)

local topBar = Instance.new("Frame")
topBar.Size = UDim2.new(1, 0, 0, 48)
topBar.BackgroundColor3 = Color3.fromRGB(25, 31, 44)
topBar.BorderSizePixel = 0
topBar.ZIndex = 12
topBar.Parent = hub
corner(topBar, 16)

local topIcon = Instance.new("ImageLabel")
topIcon.AnchorPoint = Vector2.new(0, 0.5)
topIcon.Position = UDim2.new(0, 12, 0.5, 0)
topIcon.Size = UDim2.fromOffset(26, 26)
topIcon.BackgroundTransparency = 1
topIcon.Image = ICON_ID
topIcon.ZIndex = 13
topIcon.Parent = topBar

local topTitle = Instance.new("TextLabel")
topTitle.Position = UDim2.new(0, 44, 0, 7)
topTitle.Size = UDim2.new(0.5, 0, 0, 18)
topTitle.BackgroundTransparency = 1
topTitle.Font = Enum.Font.GothamBold
topTitle.Text = BRAND_NAME
topTitle.TextColor3 = Color3.fromRGB(246, 249, 255)
topTitle.TextSize = 15
topTitle.TextXAlignment = Enum.TextXAlignment.Left
topTitle.ZIndex = 13
topTitle.Parent = topBar

local profileName, profileMode = getGameProfile()
local profileBadge = Instance.new("TextLabel")
profileBadge.Position = UDim2.new(0, 44, 0, 25)
profileBadge.Size = UDim2.new(0.55, 0, 0, 14)
profileBadge.BackgroundTransparency = 1
profileBadge.Font = Enum.Font.GothamMedium
profileBadge.Text = ("%s • %s"):format(profileName, profileMode)
profileBadge.TextColor3 = Color3.fromRGB(115, 195, 255)
profileBadge.TextSize = 10
profileBadge.TextXAlignment = Enum.TextXAlignment.Left
profileBadge.ZIndex = 13
profileBadge.Parent = topBar

local yellowBtn = Instance.new("TextButton")
yellowBtn.AnchorPoint = Vector2.new(1, 0.5)
yellowBtn.Position = UDim2.new(1, -46, 0.5, 0)
yellowBtn.Size = UDim2.fromOffset(28, 28)
yellowBtn.BackgroundColor3 = Color3.fromRGB(250, 204, 21)
yellowBtn.Font = Enum.Font.GothamBold
yellowBtn.Text = "-"
yellowBtn.TextColor3 = Color3.fromRGB(20, 20, 20)
yellowBtn.TextSize = 16
yellowBtn.ZIndex = 14
yellowBtn.Parent = topBar
corner(yellowBtn, 8)

local redBtn = Instance.new("TextButton")
redBtn.AnchorPoint = Vector2.new(1, 0.5)
redBtn.Position = UDim2.new(1, -12, 0.5, 0)
redBtn.Size = UDim2.fromOffset(28, 28)
redBtn.BackgroundColor3 = Color3.fromRGB(239, 68, 68)
redBtn.Font = Enum.Font.GothamBold
redBtn.Text = "X"
redBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
redBtn.TextSize = 12
redBtn.ZIndex = 14
redBtn.Parent = topBar
corner(redBtn, 8)

-- Confirm Kill Modal
local confirmModal = Instance.new("Frame")
confirmModal.AnchorPoint = Vector2.new(0.5, 0.5)
confirmModal.Position = UDim2.fromScale(0.5, 0.5)
confirmModal.Size = UDim2.fromOffset(280, 132)
confirmModal.BackgroundColor3 = Color3.fromRGB(22, 26, 36)
confirmModal.Visible = false
confirmModal.ZIndex = 90
confirmModal.Parent = screenGui
corner(confirmModal, 12)
stroke(confirmModal, Color3.fromRGB(239, 68, 68), 0.25, 1.5)

local cTitle = Instance.new("TextLabel")
cTitle.Position = UDim2.new(0, 12, 0, 12)
cTitle.Size = UDim2.new(1, -24, 0, 20)
cTitle.BackgroundTransparency = 1
cTitle.Font = Enum.Font.GothamBold
cTitle.Text = "Shutdown ZyroBox?"
cTitle.TextColor3 = Color3.fromRGB(255, 255, 255)
cTitle.TextSize = 14
cTitle.ZIndex = 91
cTitle.Parent = confirmModal

local cDesc = Instance.new("TextLabel")
cDesc.Position = UDim2.new(0, 12, 0, 34)
cDesc.Size = UDim2.new(1, -24, 0, 38)
cDesc.BackgroundTransparency = 1
cDesc.Font = Enum.Font.Gotham
cDesc.Text = "All active UI loops and states will turn OFF 100%."
cDesc.TextColor3 = Color3.fromRGB(180, 190, 208)
cDesc.TextSize = 11
cDesc.TextWrapped = true
cDesc.ZIndex = 91
cDesc.Parent = confirmModal

local cancelKill = Instance.new("TextButton")
cancelKill.Position = UDim2.new(0, 14, 1, -42)
cancelKill.Size = UDim2.new(0.45, -18, 0, 30)
cancelKill.BackgroundColor3 = Color3.fromRGB(55, 65, 85)
cancelKill.Font = Enum.Font.GothamBold
cancelKill.Text = "Cancel"
cancelKill.TextColor3 = Color3.fromRGB(255, 255, 255)
cancelKill.TextSize = 12
cancelKill.ZIndex = 91
cancelKill.Parent = confirmModal
corner(cancelKill, 8)

local acceptKill = Instance.new("TextButton")
acceptKill.Position = UDim2.new(0.55, 4, 1, -42)
acceptKill.Size = UDim2.new(0.45, -18, 0, 30)
acceptKill.BackgroundColor3 = Color3.fromRGB(239, 68, 68)
acceptKill.Font = Enum.Font.GothamBold
acceptKill.Text = "Kill 100%"
acceptKill.TextColor3 = Color3.fromRGB(255, 255, 255)
acceptKill.TextSize = 12
acceptKill.ZIndex = 91
acceptKill.Parent = confirmModal
corner(acceptKill, 8)

local function makeDraggable(handle, target)
	local dragging, startInput, startPos
	trackConn(handle.InputBegan:Connect(function(input)
		if input.UserInputType == Enum.UserInputType.MouseButton1 or input.UserInputType == Enum.UserInputType.Touch then
			dragging = true
			startInput = input.Position
			startPos = target.Position
		end
	end))
	trackConn(UserInputService.InputChanged:Connect(function(input)
		if dragging and (input.UserInputType == Enum.UserInputType.MouseMovement or input.UserInputType == Enum.UserInputType.Touch) then
			local d = input.Position - startInput
			target.Position = UDim2.new(startPos.X.Scale, startPos.X.Offset + d.X, startPos.Y.Scale, startPos.Y.Offset + d.Y)
		end
	end))
	trackConn(UserInputService.InputEnded:Connect(function(input)
		if input.UserInputType == Enum.UserInputType.MouseButton1 or input.UserInputType == Enum.UserInputType.Touch then
			dragging = false
		end
	end))
end

makeDraggable(topBar, hub)
makeDraggable(floatBtn, floatBtn)

yellowBtn.MouseButton1Click:Connect(function()
	hub.Visible = false
	floatBtn.Visible = true
	pushToast("Minimized", "Tap yellow ZyroBox icon to reopen.", 3)
end)

floatBtn.MouseButton1Click:Connect(function()
	floatBtn.Visible = false
	hub.Visible = true
end)

redBtn.MouseButton1Click:Connect(function()
	confirmModal.Visible = true
end)

cancelKill.MouseButton1Click:Connect(function()
	confirmModal.Visible = false
end)

acceptKill.MouseButton1Click:Connect(function()
	isKilled = true
	for _, conn in ipairs(connections) do
		pcall(function() conn:Disconnect() end)
	end
	table.clear(connections)
	if blur then pcall(function() blur:Destroy() end) end
	if screenGui then pcall(function() screenGui:Destroy() end) end
end)

-- Scroll Content
local content = Instance.new("ScrollingFrame")
content.Position = UDim2.new(0, 12, 0, 56)
content.Size = UDim2.new(1, -24, 1, -66)
content.BackgroundTransparency = 1
content.ScrollBarThickness = 3
content.CanvasSize = UDim2.new(0, 0, 0, 360)
content.ZIndex = 11
content.Parent = hub

local cList = Instance.new("UIListLayout", content)
cList.Padding = UDim.new(0, 8)
cList.SortOrder = Enum.SortOrder.LayoutOrder

-- Player Card + Ping Wave
local execName, execVer = getRuntimeInfo()
local playerCard = Instance.new("Frame")
playerCard.Size = UDim2.new(1, 0, 0, 78)
playerCard.BackgroundColor3 = Color3.fromRGB(24, 30, 42)
playerCard.LayoutOrder = 1
playerCard.ZIndex = 12
playerCard.Parent = content
corner(playerCard, 12)
stroke(playerCard, Color3.fromRGB(255, 255, 255), 0.88, 1)

local avatar = Instance.new("ImageLabel")
avatar.AnchorPoint = Vector2.new(0, 0.5)
avatar.Position = UDim2.new(0, 10, 0.5, 0)
avatar.Size = UDim2.fromOffset(52, 52)
avatar.BackgroundColor3 = Color3.fromRGB(16, 20, 29)
avatar.Image = ICON_ID
avatar.ZIndex = 13
avatar.Parent = playerCard
corner(avatar, 999)

task.spawn(function()
	local ok, thumb = pcall(function()
		return Players:GetUserThumbnailAsync(player.UserId, Enum.ThumbnailType.HeadShot, Enum.ThumbnailSize.Size150x150)
	end)
	if ok and thumb and not isKilled then avatar.Image = thumb end
end)

local displayLbl = Instance.new("TextLabel")
displayLbl.Position = UDim2.new(0, 70, 0, 10)
displayLbl.Size = UDim2.new(0.45, 0, 0, 18)
displayLbl.BackgroundTransparency = 1
displayLbl.Font = Enum.Font.GothamBold
displayLbl.Text = player.DisplayName
displayLbl.TextColor3 = Color3.fromRGB(246, 249, 255)
displayLbl.TextSize = 14
displayLbl.TextXAlignment = Enum.TextXAlignment.Left
displayLbl.ZIndex = 13
displayLbl.Parent = playerCard

local handleLbl = Instance.new("TextLabel")
handleLbl.Position = UDim2.new(0, 70, 0, 30)
handleLbl.Size = UDim2.new(0.45, 0, 0, 15)
handleLbl.BackgroundTransparency = 1
handleLbl.Font = Enum.Font.GothamMedium
handleLbl.Text = "@" .. player.Name
handleLbl.TextColor3 = Color3.fromRGB(155, 170, 192)
handleLbl.TextSize = 11
handleLbl.TextXAlignment = Enum.TextXAlignment.Left
handleLbl.ZIndex = 13
handleLbl.Parent = playerCard

local execLbl = Instance.new("TextLabel")
execLbl.Position = UDim2.new(0, 70, 0, 48)
execLbl.Size = UDim2.new(0.5, 0, 0, 15)
execLbl.BackgroundTransparency = 1
execLbl.Font = Enum.Font.Gotham
execLbl.Text = ("%s (%s)"):format(execName, execVer)
execLbl.TextColor3 = Color3.fromRGB(115, 195, 255)
execLbl.TextSize = 10
execLbl.TextXAlignment = Enum.TextXAlignment.Left
execLbl.ZIndex = 13
execLbl.Parent = playerCard

local pingBox = Instance.new("Frame")
pingBox.AnchorPoint = Vector2.new(1, 0.5)
pingBox.Position = UDim2.new(1, -10, 0.5, 0)
pingBox.Size = UDim2.fromOffset(136, 58)
pingBox.BackgroundColor3 = Color3.fromRGB(12, 16, 24)
pingBox.ZIndex = 13
pingBox.Parent = playerCard
corner(pingBox, 10)
stroke(pingBox, Color3.fromRGB(255, 255, 255), 0.88, 1)

local BAR_COUNT = 12
local waveBars = {}
for i = 1, BAR_COUNT do
	local b = Instance.new("Frame")
	b.AnchorPoint = Vector2.new(0, 1)
	b.Position = UDim2.new(0, 8 + (i - 1) * 10, 1, -6)
	b.Size = UDim2.fromOffset(6, 10)
	b.BackgroundColor3 = Color3.fromRGB(115, 195, 255)
	b.BackgroundTransparency = 0.55
	b.BorderSizePixel = 0
	b.ZIndex = 14
	b.Parent = pingBox
	corner(b, 3)
	waveBars[i] = b
end

local pingBall = Instance.new("Frame")
pingBall.AnchorPoint = Vector2.new(0.5, 0.5)
pingBall.Position = UDim2.new(0.5, 0, 0.65, 0)
pingBall.Size = UDim2.fromOffset(12, 12)
pingBall.BackgroundColor3 = Color3.fromRGB(74, 222, 128)
pingBall.BorderSizePixel = 0
pingBall.ZIndex = 16
pingBall.Parent = pingBox
corner(pingBall, 999)

local pingText = Instance.new("TextLabel")
pingText.Position = UDim2.new(0, 6, 0, 3)
pingText.Size = UDim2.new(1, -12, 0, 14)
pingText.BackgroundTransparency = 1
pingText.Font = Enum.Font.GothamBold
pingText.Text = "PING -- ms"
pingText.TextColor3 = Color3.fromRGB(240, 245, 255)
pingText.TextSize = 10
pingText.TextXAlignment = Enum.TextXAlignment.Left
pingText.ZIndex = 17
pingText.Parent = pingBox

-- Dropdown Stats
local dropBtn = Instance.new("TextButton")
dropBtn.Size = UDim2.new(1, 0, 0, 34)
dropBtn.BackgroundColor3 = Color3.fromRGB(24, 30, 42)
dropBtn.Font = Enum.Font.GothamBold
dropBtn.Text = "  Dashboard Details (HP, Speed, Age)  ▾"
dropBtn.TextColor3 = Color3.fromRGB(235, 242, 252)
dropBtn.TextSize = 12
dropBtn.TextXAlignment = Enum.TextXAlignment.Left
dropBtn.LayoutOrder = 2
dropBtn.ZIndex = 12
dropBtn.Parent = content
corner(dropBtn, 10)

local dropPanel = Instance.new("Frame")
dropPanel.Size = UDim2.new(1, 0, 0, 96)
dropPanel.BackgroundColor3 = Color3.fromRGB(19, 24, 35)
dropPanel.ClipsDescendants = true
dropPanel.LayoutOrder = 3
dropPanel.ZIndex = 12
dropPanel.Parent = content
corner(dropPanel, 10)

local grid = Instance.new("UIGridLayout", dropPanel)
grid.CellSize = UDim2.new(0.5, -12, 0, 36)
grid.CellPadding = UDim2.fromOffset(8, 8)
grid.HorizontalAlignment = Enum.HorizontalAlignment.Center
grid.VerticalAlignment = Enum.VerticalAlignment.Center

local function statTile(label)
	local f = Instance.new("Frame")
	f.BackgroundColor3 = Color3.fromRGB(13, 17, 25)
	f.ZIndex = 13
	f.Parent = dropPanel
	corner(f, 8)

	local l = Instance.new("TextLabel")
	l.Position = UDim2.new(0, 8, 0, 3)
	l.Size = UDim2.new(1, -16, 0, 12)
	l.BackgroundTransparency = 1
	l.Font = Enum.Font.Gotham
	l.Text = label
	l.TextColor3 = Color3.fromRGB(145, 160, 180)
	l.TextSize = 9
	l.TextXAlignment = Enum.TextXAlignment.Left
	l.ZIndex = 14
	l.Parent = f

	local v = Instance.new("TextLabel")
	v.Position = UDim2.new(0, 8, 0, 16)
	v.Size = UDim2.new(1, -16, 0, 15)
	v.BackgroundTransparency = 1
	v.Font = Enum.Font.GothamBold
	v.Text = "-"
	v.TextColor3 = Color3.fromRGB(245, 248, 255)
	v.TextSize = 11
	v.TextXAlignment = Enum.TextXAlignment.Left
	v.ZIndex = 14
	v.Parent = f
	return v
end

local hpVal = statTile("HP")
local speedVal = statTile("SPEED")
local ageVal = statTile("ACCOUNT AGE")
local placeVal = statTile("PLACE ID")

local openDrop = true
dropBtn.MouseButton1Click:Connect(function()
	openDrop = not openDrop
	dropBtn.Text = openDrop and "  Dashboard Details (HP, Speed, Age)  ▾" or "  Dashboard Details (HP, Speed, Age)  ▸"
	pcall(function()
		tween(dropPanel, 0.2, { Size = UDim2.new(1, 0, 0, openDrop and 96 or 0) })
	end)
end)

-- Local Fake Identity
local fakeRow = Instance.new("Frame")
fakeRow.Size = UDim2.new(1, 0, 0, 44)
fakeRow.BackgroundColor3 = Color3.fromRGB(24, 30, 42)
fakeRow.LayoutOrder = 4
fakeRow.ZIndex = 12
fakeRow.Parent = content
corner(fakeRow, 10)

local fakeBox = Instance.new("TextBox")
fakeBox.AnchorPoint = Vector2.new(0, 0.5)
fakeBox.Position = UDim2.new(0, 8, 0.5, 0)
fakeBox.Size = UDim2.new(1, -96, 0, 30)
fakeBox.BackgroundColor3 = Color3.fromRGB(12, 16, 24)
fakeBox.Font = Enum.Font.Gotham
fakeBox.PlaceholderText = "Local UI name preview..."
fakeBox.Text = ""
fakeBox.TextColor3 = Color3.fromRGB(240, 245, 255)
fakeBox.TextSize = 11
fakeBox.ClearTextOnFocus = false
fakeBox.ZIndex = 13
fakeBox.Parent = fakeRow
corner(fakeBox, 8)

local applyBtn = Instance.new("TextButton")
applyBtn.AnchorPoint = Vector2.new(1, 0.5)
applyBtn.Position = UDim2.new(1, -8, 0.5, 0)
applyBtn.Size = UDim2.fromOffset(76, 30)
applyBtn.BackgroundColor3 = Color3.fromRGB(115, 195, 255)
applyBtn.Font = Enum.Font.GothamBold
applyBtn.Text = "Apply UI"
applyBtn.TextColor3 = Color3.fromRGB(12, 16, 24)
applyBtn.TextSize = 11
applyBtn.ZIndex = 13
applyBtn.Parent = fakeRow
corner(applyBtn, 8)

applyBtn.MouseButton1Click:Connect(function()
	displayLbl.Text = fakeBox.Text ~= "" and fakeBox.Text or player.DisplayName
	pushToast("Local Identity", "Local UI preview updated.", 3)
end)

-- Telemetry Loop
local pingHist = table.create(BAR_COUNT, 10)
local acc = 0
trackConn(RunService.Heartbeat:Connect(function(dt)
	if isKilled or not hub.Visible then return end
	local char = player.Character
	local hum = char and char:FindFirstChildOfClass("Humanoid")
	hpVal.Text = hum and ("%d/%d"):format(math.round(hum.Health), math.round(hum.MaxHealth)) or "N/A"
	speedVal.Text = hum and ("%.1f"):format(hum.WalkSpeed) or "N/A"
	ageVal.Text = ("%d days"):format(player.AccountAge)
	placeVal.Text = tostring(game.PlaceId)

	acc += dt
	if acc >= 0.25 then
		acc = 0
		local ms = 0
		local ok, item = pcall(function() return Stats.Network.ServerStatsItem["Data Ping"] end)
		if ok and item then ms = tonumber(item:GetValue()) or 0 end
		local norm = math.clamp(ms / 250, 0, 1)
		pcall(function()
			tween(pingBall, 0.2, { Position = UDim2.new(0.5, 0, 0.82 - norm * 0.52, 0) })
		end)
		pingBall.BackgroundColor3 = ms < 90 and Color3.fromRGB(74, 222, 128)
			or (ms < 180 and Color3.fromRGB(250, 204, 21) or Color3.fromRGB(239, 68, 68))
		pingText.Text = ("PING %.0f ms"):format(ms)

		table.remove(pingHist, 1)
		table.insert(pingHist, math.clamp(6 + norm * 32, 6, 38))
		for i = 1, BAR_COUNT do
			pcall(function()
				tween(waveBars[i], 0.18, { Size = UDim2.fromOffset(6, pingHist[i]) })
			end)
		end
	end
end))

-- Real Load Tasks (runs AFTER 5s fake load)
local realTasks = {
	{ label = "Verifying game state...", run = function() if not game:IsLoaded() then game.Loaded:Wait() end end },
	{ label = "Binding profile & runtime...", run = function() getGameProfile(); getRuntimeInfo() end },
	{ label = "Mounting ZyroBox modules...", run = function() player:WaitForChild("PlayerGui") end },
}

local function runBootSequence()
	pcall(function()
		tween(blur, 0.25, { Size = 8 })
	end)

	-- Phase 1: Fake Load (5s -> 0% to 65%)
	local startClock = os.clock()
	while (os.clock() - startClock) < FAKE_LOAD_SECONDS do
		if isKilled then return end
		local ratio = math.clamp((os.clock() - startClock) / FAKE_LOAD_SECONDS, 0, 1)
		fill.Size = UDim2.fromScale(ratio * 0.65, 1)
		statusLbl.Text = ("Warming up... %.1fs"):format(math.max(0, FAKE_LOAD_SECONDS - (os.clock() - startClock)))
		task.wait(0.05)
	end

	-- Phase 2: Real Load (65% -> 100%)
	for i, item in ipairs(realTasks) do
		if isKilled then return end
		statusLbl.Text = item.label
		local ok, err = pcall(item.run)
		if not ok then
			warn("[ZyroBox] Task error:", err)
		end
		local realRatio = 0.65 + (i / math.max(1, #realTasks)) * 0.35
		pcall(function()
			tween(fill, 0.2, { Size = UDim2.fromScale(realRatio, 1) })
		end)
		task.wait(0.05)
	end

	if isKilled then return end
	statusLbl.Text = "Ready"
	task.wait(0.15)

	pcall(function()
		tween(blur, 0.25, { Size = 0 })
	end)
	if backdrop then
		backdrop:Destroy()
	end

	hub.Visible = true
	pushToast("ZyroBox Ready", "Welcome to ZyroBox. Press C or X.", 4.5)
	pushToast("Profile", ("%s (%s)"):format(profileName, profileMode), 4.5)
end

task.spawn(function()
	local ok, err = pcall(runBootSequence)
	if not ok then
		warn("[ZyroBox] Boot fallback triggered:", err)
		if backdrop then pcall(function() backdrop:Destroy() end) end
		hub.Visible = true
	end
end)
