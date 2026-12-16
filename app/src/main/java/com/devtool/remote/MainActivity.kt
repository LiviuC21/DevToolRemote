<<<<<<< SEARCH
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_menu)
        supportActionBar?.title = "DevTool Remote"
    }

    private fun populateDrawerMenu() {
        val menu = navView.menu
        menu.clear()
        menu.add(Menu.NONE, R.id.nav_add_computer, Menu.NONE, "+ Add Computer")
        val computers = computerRepository.getComputers()
        for (computer in computers) {
            menu.add(Menu.NONE, computer.id.hashCode(), Menu.NONE, computer.name)
        }
        navView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_add_computer -> {
                    showAddEditPcDialog()
                    true
                }
                else -> {
                    val selectedComputer = computers.find { it.id == item.title.toString() }
                    if (selectedComputer != null) {
                        viewModel.setActiveComputer(selectedComputer)
                        updateUiForActiveComputer(selectedComputer)
                    }
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
            }
        }
    }

    private fun showAddEditPcDialog() {
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Add/Edit PC")
            .setView(R.layout.dialog_add_edit_pc)
            .setPositiveButton("Save") { dialog, _ ->
                val name = dialog.findViewById<EditText>(R.id.pc_name)?.text.toString()
                val tailscaleIp = dialog.findViewById<EditText>(R.id.tailscale_ip)?.text.toString()
                val port = dialog.findViewById<EditText>(R.id.port)?.text.toString().toIntOrNull() ?: 8765
                if (name.isNotEmpty() && tailscaleIp.isNotEmpty()) {
                    val computer = Computer(name, tailscaleIp, port)
                    computerRepository.saveComputer(computer)
                    populateDrawerMenu()
                }
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        dialog.show()
    }

    private fun updateUiForActiveComputer(computer: Computer) {
        binding.statusIndicator.text = "Active PC: ${computer.name}"
        binding.projectDetailsTextView.text = "Loading..."
        binding.progressBar.progress = 0
        binding.cpuTempTextView.text = "Loading..."
        binding.cpuTempCard.setCardBackgroundColor(resources.getColor(R.color.cpu_temp_green))
        binding.logTextView.text = "Loading..."
        binding.logTextView.scrollTo(0, binding.logTextView.height)
        handler.postDelayed(runnable, 2500)
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(runnable, 2500)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(runnable)
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(runnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(runnable)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                drawerLayout.openDrawer(GravityCompat.START)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
=======
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_menu)
        supportActionBar?.title = "DevTool Remote"
    }

    private fun populateDrawerMenu() {
        val menu = navView.menu
        menu.clear()
        menu.add(Menu.NONE, R.id.nav_add_computer, Menu.NONE, "+ Add Computer")
        val computers = computerRepository.getComputers()
        for (computer in computers) {
            val menuItem = menu.add(Menu.NONE, computer.id.hashCode(), Menu.NONE, computer.name)
            menuItem.setOnMenuItemClickListener {
                val selectedComputer = computers.find { it.id == computer.id }
                if (selectedComputer != null) {
                    viewModel.setActiveComputer(selectedComputer)
                    updateUiForActiveComputer(selectedComputer)
                }
                drawerLayout.closeDrawer(GravityCompat.START)
                true
            }
        }
    }

    private fun showAddEditPcDialog() {
        val customView = layoutInflater.inflate(R.layout.dialog_add_edit_pc, null)
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Add/Edit PC")
            .setView(customView)
            .setPositiveButton("Save") { dialog, _ ->
                val name = customView.findViewById<EditText>(R.id.name_edit_text)?.text.toString()
                val tailscaleIp = customView.findViewById<EditText>(R.id.tailscale_ip_edit_text)?.text.toString()
                if (name.isNotEmpty() && tailscaleIp.isNotEmpty()) {
                    val computer = Computer(name, tailscaleIp)
                    computerRepository.saveComputer(computer)
                    populateDrawerMenu()
                }
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        dialog.show()
    }

    private fun updateUiForActiveComputer(computer: Computer) {
        binding.statusIndicator.text = "Active PC: ${computer.name}"
        binding.projectDetailsTextView.text = "Loading..."
        binding.progressBar.progress = 0
        binding.cpuTempTextView.text = "Loading..."
        binding.cpuTempCard.setCardBackgroundColor(resources.getColor(R.color.cpu_temp_green))
        binding.logTextView.text = "Loading..."
        binding.logTextView.typeface = android.graphics.Typeface.MONOSPACE
        binding.logTextView.scrollTo(0, binding.logTextView.height)
        handler.postDelayed(runnable, 2500)
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(runnable, 2500)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(runnable)
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(runnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(runnable)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                drawerLayout.openDrawer(GravityCompat.START)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
