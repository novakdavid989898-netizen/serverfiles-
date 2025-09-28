# 🎮 Unite and Die Dashboard - Setup Guide

## 📋 **Prerequisites**

You need to install **Node.js** first to run the dashboard.

### **Step 1: Install Node.js**
1. Go to https://nodejs.org/
2. Download the **LTS version** (recommended)
3. Run the installer and follow the setup wizard
4. **Restart PowerShell** after installation

### **Step 2: Verify Installation**
Open a new PowerShell window and run:
```powershell
node --version
npm --version
```
You should see version numbers if installed correctly.

## 🚀 **Installation Steps**

### **Step 3: Install Server Dependencies**
```powershell
cd "C:\Users\basement\Desktop\New folder\UniteAndDie-Dashboard"
npm install
```

### **Step 4: Install Client Dependencies**
```powershell
cd client
npm install
```

### **Step 5: Update Database Path**
Edit `server/database.js` and update the database path to match your Minecraft server:
```javascript
const DB_PATH = path.join(__dirname, 'YOUR_MINECRAFT_SERVER_PATH/plugins/UniteAndDie/dinero.db');
```

## 🌐 **Running the Application**

### **Option 1: Development Mode (Recommended)**
In the main dashboard directory, run:
```powershell
npm run dev
```
This starts both the API server and React frontend.

### **Option 2: Separate Processes**
**Terminal 1 - API Server:**
```powershell
npm run server
```

**Terminal 2 - React Frontend:**
```powershell
npm run client
```

## 📱 **Access the Dashboard**

Once running, you can access the dashboard at:
- **Your computer:** http://172.22.5.219:3000
- **Other ZeroTier users:** http://172.22.5.219:3000

## 🎯 **Getting Your Player ID**

1. Join your Minecraft server
2. Type: `/playerid`
3. Use the 9-character ID to log into the dashboard

## 🛠️ **Troubleshooting**

### **API Connection Issues:**
- Make sure your Minecraft server is running
- Verify the database path in `server/database.js`
- Check that port 3001 is not blocked

### **Frontend Issues:**
- Clear your browser cache
- Try accessing http://localhost:3000 first
- Check browser console for errors

### **ZeroTier Network Issues:**
- Verify 172.22.5.219 is your correct ZeroTier IP
- Make sure other users are authorized on your ZeroTier network
- Test with `ping 172.22.5.219` from other devices

## 🎨 **Features**

✅ **Beautiful Login** - 9-character Player ID authentication  
✅ **Real-time Dashboard** - Balance, jobs, achievements  
✅ **Market Overview** - Live item prices and trends  
✅ **Job System** - Track deliveries, streaks, locations  
✅ **Responsive Design** - Works on desktop, tablet, mobile  
✅ **ZeroTier Ready** - Accessible across your network  

## 💡 **Tips**

- Keep your Minecraft server running for real-time data
- The dashboard updates automatically when you make deliveries
- Use the market page to track profitable items
- Specialist perks activate at 5+ delivery streaks

---

**Need help?** Make sure Node.js is installed and try again! 🚀
