package tools.redstone.redstonetools.utils;

import com.sk89q.worldedit.session.request.Request;

public class Requests {
	// this better version doesnt work on paper cuz no mixins
//		Request request = RequestAccessor.newInstance();
//		RequestAccessor accessor = (RequestAccessor) (Object) request;
//		accessor.setValid(true);
//		try {
//			return ScopedValue.where(RequestAccessor.getCurrentRequest(), request).call(op);
//		} finally {
//			accessor.invokeInvalidate();
//		}
//
	//? if >=26.1.2 {
	@SuppressWarnings("unchecked")
	public static <R, X extends Throwable> R callWithRequest(ScopedValue.CallableOp<? extends R, X> op) throws X {
		Object[] values = new Object[2];
		Request.runWithRequest(() -> {
			try {
				values[0] = op.call();
			} catch (Throwable t) {
                values[1] = t; // t has to be of type X due to CallableOp already working like that
			}
		});

		if (values[1] != null) {
			throw (X) values[1];
		}
		return (R) values[0];
	}
	//? }
}
