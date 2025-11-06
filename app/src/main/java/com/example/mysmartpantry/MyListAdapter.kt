//package arshdeep_kaur.myrun3.com
//
//import android.content.Context
//import android.view.View
//import android.view.ViewGroup
//import android.widget.BaseAdapter
//import android.widget.TextView
//import org.w3c.dom.Comment
//
//class MyListAdapter(private val context: Context, private var list: List<ExerciseEntry>):
//    BaseAdapter() {
//    override fun getItem(position: Int): Any {
//        return list.get(position)
//    }
//
//    override fun getItemId(position: Int): Long {
//        return position.toLong()
//    }
//
//    override fun getCount(): Int {
//        return list.size
//    }
//
//    override fun getView(position: Int, view: View?, parent: ViewGroup?): View{
//        val view = View.inflate(context, R.layout.layout_adapter, null)
//        val textViewId = view.findViewById<TextView>(R.id.typeInput)
//        val inputTypeInt = list[position].inputType
//        val inputTypeText = when (inputTypeInt) {
//            0 -> "Manual Entry"
//            1 -> "GPS"
//            2 -> "Automatic"
//            else -> "Unknown"
//        }
//        textViewId.text = inputTypeText
//
//        val textViewId2 = view.findViewById<TextView>(R.id.typeActivity)
//        val actTypeInt = list[position].activityType
//        val actTypeText = when (actTypeInt) {
//            0 -> "Running"
//            1 -> "Walking"
//            2 -> "Standing"
//            3 -> "Cycling"
//            4 -> "Hiking"
//            5 -> "Downhill Skiing"
//            6 -> "Cross-Country Skiing"
//            7 -> "Snowboarding"
//            8 -> "Skating"
//            9 -> "Swimming"
//            10 -> "Mountain Biking"
//            11 -> "Wheelchair"
//            12 -> "Elliptical"
//            13 -> "Other"
//            else -> "Unknown"
//        }
//        textViewId2.text = actTypeText
//
//        val textViewId3 = view.findViewById<TextView>(R.id.timeDate)
//        val dateTimeLong = list[position].dateTime
//        val sdf = java.text.SimpleDateFormat("HH:mm:ss MMM d yyyy", java.util.Locale.getDefault())
//        val dateString = sdf.format(java.util.Date(dateTimeLong))
//        textViewId3.text = dateString
//
//        val textViewId4 = view.findViewById<TextView>(R.id.duratn)
//        val duration = if (list[position].duration < 0) 0.0 else list[position].duration
//        val minutes = duration.toInt()
//        val seconds = ((duration - minutes) * 60).toInt()
//        val formattedDuration = "$minutes mins $seconds sec"
//        textViewId4.text = formattedDuration
//
//        val textViewId5 = view.findViewById<TextView>(R.id.dist)
//        val distance = if (list[position].distance < 0) 0.0 else list[position].distance
//        val unitPref = Utils.getUnitPreference(context)
//        val distanceText = if (unitPref == "imperial") {
//            // Convert km to miles
//            val miles = distance * 0.621371
//            String.format("%.1f mi", miles)
//        } else {
//            // default Metric
//            String.format("%.1f km", distance)
//        }
//        textViewId5.text = distanceText
//
//
//        return view
//    }
//
//    fun replace(newList: List<ExerciseEntry>){
//        list = newList
//    }
//}